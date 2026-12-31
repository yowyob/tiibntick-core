package com.yowyob.tiibntick.core.gofreelancer.adapter.out.storage;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.FileStoragePort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Local filesystem implementation of {@link FileStoragePort}.
 *
 * <p>Two zones (audit 2026-12-25, F2):
 * <ul>
 *   <li>{@code uploads/images/} — pictures shown to the other party, served by {@code StoredFilesController};</li>
 *   <li>{@code uploads/private/} — identity documents, never served as static files, handed out to their owner or to
 *       staff only.</li>
 * </ul>
 * Whatever the client sends, the stored file is JPEG, PNG, WebP or PDF recognised by its first bytes, within the size
 * limit, under a generated name whose extension is derived from the content. A refused file is an error, not an empty
 * path. Naming convention: {@code <prefix>_<uuid>.<ext>}.
 *
 * @author MANFOUO Braun
 */
@Slf4j
@Component
public class LocalFileStorageAdapter implements FileStoragePort {

    static final String PUBLIC_DIR = "uploads/images";
    static final String PRIVATE_DIR = "uploads/private";
    private static final Pattern SAFE_NAME = Pattern.compile("[A-Za-z0-9_-]{1,64}\\.(jpg|png|webp|pdf)");
    private static final Pattern SAFE_PREFIX = Pattern.compile("[a-z0-9_]{1,40}");

    private final long maxBytes;

    public LocalFileStorageAdapter(@Value("${tnt.gofp.upload.max-bytes:5242880}") long maxBytes) {
        this.maxBytes = maxBytes;
        for (String dir : new String[]{PUBLIC_DIR, PRIVATE_DIR}) {
            try {
                Files.createDirectories(Paths.get(dir));
            } catch (Exception e) {
                log.warn("Could not pre-create upload directory '{}': {}", dir, e.getMessage());
            }
        }
    }

    public LocalFileStorageAdapter() {
        this(5_242_880L);
    }

    // ── content recognition ───────────────────────────────────────────────────

    /** The extension for the content, or null when it is not an accepted type. */
    static String extensionOf(byte[] b) {
        if (b == null || b.length < 12) return null;
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "jpg";
        if ((b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return "png";
        if (b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "webp";
        }
        if (b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F') return "pdf";
        return null;
    }

    static String contentTypeOf(String extension) {
        return switch (extension) {
            case "jpg" -> "image/jpeg";
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            case "pdf" -> "application/pdf";
            default -> "application/octet-stream";
        };
    }

    private static boolean isPrivate(String prefix) {
        return PRIVATE_PREFIXES.contains(prefix);
    }

    private static ResponseStatusException refused(HttpStatus status, String why) {
        return new ResponseStatusException(status, why);
    }

    /** A checked upload: the generated file name, its content type and the zone it belongs to. */
    public record Checked(String filename, String contentType, boolean priv) {
        /** The path handed back to the caller (and served by {@code StoredFilesController}). */
        public String url() {
            return priv ? PRIVATE_URL_BASE + filename : PUBLIC_DIR + "/" + filename;
        }
    }

    /**
     * Validates the bytes (prefix, size, content recognised by its first bytes) and generates the stored name. Used by
     * the disk storage and by the MinIO one, so that both accept exactly the same files.
     */
    public Checked check(byte[] bytes, String prefix) {
        if (prefix == null || !SAFE_PREFIX.matcher(prefix).matches()) {
            throw new IllegalArgumentException("Invalid file prefix");
        }
        if (bytes == null || bytes.length == 0) {
            throw refused(HttpStatus.BAD_REQUEST, "The file is empty");
        }
        if (bytes.length > maxBytes) {
            throw refused(HttpStatus.PAYLOAD_TOO_LARGE, "The file is larger than " + maxBytes + " bytes");
        }
        String ext = extensionOf(bytes);
        if (ext == null) {
            throw refused(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Only JPEG, PNG, WebP and PDF files are accepted");
        }
        return new Checked(prefix + "_" + UUID.randomUUID() + "." + ext, contentTypeOf(ext), isPrivate(prefix));
    }

    /** Validates the bytes, writes them under a generated name in the right zone and returns the stored path. */
    private String store(byte[] bytes, String prefix) throws IOException {
        Checked c = check(bytes, prefix);
        Path dir = Paths.get(c.priv() ? PRIVATE_DIR : PUBLIC_DIR);
        Files.createDirectories(dir);
        Files.write(dir.resolve(c.filename()), bytes);
        return c.url();
    }

    /** The content of an upload, read through a scratch file and refused when larger than the limit. */
    public Mono<byte[]> readPart(FilePart filePart) {
        if (filePart == null) {
            return Mono.error(refused(HttpStatus.BAD_REQUEST, "A file is required"));
        }
        return Mono.fromCallable(() -> Files.createTempFile("gofp-upload-", ".part"))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(tmp -> filePart.transferTo(tmp)
                        .then(Mono.fromCallable(() -> {
                            long size = Files.size(tmp);
                            if (size > maxBytes) {
                                throw refused(HttpStatus.PAYLOAD_TOO_LARGE, "The file is larger than " + maxBytes + " bytes");
                            }
                            return Files.readAllBytes(tmp);
                        }).subscribeOn(Schedulers.boundedElastic()))
                        .doFinally(sig -> {
                            try {
                                Files.deleteIfExists(tmp);
                            } catch (IOException e) {
                                log.debug("Scratch upload file {} not removed: {}", tmp, e.getMessage());
                            }
                        }));
    }

    /** The bytes of a base64 image, with or without its {@code data:} header. */
    public byte[] decodeBase64(String base64Image) {
        String data = base64Image.contains(",") ? base64Image.substring(base64Image.indexOf(',') + 1) : base64Image;
        try {
            return Base64.getDecoder().decode(data.trim());
        } catch (IllegalArgumentException e) {
            throw refused(HttpStatus.BAD_REQUEST, "The image is not valid base64");
        }
    }

    // ── writes ────────────────────────────────────────────────────────────────

    @Override
    public Mono<String> saveBase64Image(String base64Image, String prefix) {
        if (base64Image == null || base64Image.isBlank()) {
            return Mono.just("");
        }
        return Mono.fromCallable(() -> store(decodeBase64(base64Image), prefix)).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<String> saveBytes(byte[] bytes, String prefix, String extension) {
        if (bytes == null || bytes.length == 0) {
            return Mono.just("");
        }
        // the extension asked for is ignored: the content decides
        return Mono.fromCallable(() -> store(bytes, prefix)).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<String> saveFilePart(FilePart filePart, String prefix) {
        // the upload is first written to a scratch file, checked, then moved under its generated name
        return readPart(filePart).flatMap(bytes -> Mono.fromCallable(() -> store(bytes, prefix))
                .subscribeOn(Schedulers.boundedElastic()));
    }

    @Override
    public Mono<Boolean> deleteFile(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return Mono.just(false);
        }
        return Mono.fromCallable(() -> {
            String name = filePath.substring(filePath.lastIndexOf('/') + 1);
            if (!SAFE_NAME.matcher(name).matches()) {
                return false;
            }
            boolean deleted = false;
            for (String dir : new String[]{PUBLIC_DIR, PRIVATE_DIR}) {
                deleted |= new File(dir, name).delete();
            }
            if (!deleted) {
                log.warn("Could not delete file (not found?): {}", name);
            }
            return deleted;
        }).subscribeOn(Schedulers.boundedElastic()).onErrorReturn(false);
    }

    // ── reads ─────────────────────────────────────────────────────────────────

    private Mono<StoredFile> read(String filename, String... dirs) {
        if (filename == null || !SAFE_NAME.matcher(filename).matches()) {
            return Mono.empty();
        }
        return Mono.fromCallable(() -> {
            for (String dir : dirs) {
                Path p = Paths.get(dir).resolve(filename).normalize();
                if (p.startsWith(Paths.get(dir).normalize()) && Files.isRegularFile(p)) {
                    byte[] bytes = Files.readAllBytes(p);
                    String ext = extensionOf(bytes);
                    return new StoredFile(bytes, contentTypeOf(ext == null ? "" : ext));
                }
            }
            return null;
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<StoredFile> openPublic(String filename) {
        if (filename == null || PRIVATE_PREFIXES.stream().anyMatch(p -> filename.startsWith(p + "_"))) {
            return Mono.empty(); // identity documents are never public, even those stored before the split
        }
        return read(filename, PUBLIC_DIR);
    }

    @Override
    public Mono<StoredFile> openPrivate(String filename) {
        return read(filename, PRIVATE_DIR, PUBLIC_DIR); // the public folder holds the identity files of before the split
    }
}
