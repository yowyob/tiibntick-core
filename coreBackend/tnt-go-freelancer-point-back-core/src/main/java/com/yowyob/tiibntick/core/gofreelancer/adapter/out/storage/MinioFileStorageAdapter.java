package com.yowyob.tiibntick.core.gofreelancer.adapter.out.storage;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.FileStoragePort;
import com.yowyob.tiibntick.core.media.port.outbound.IObjectStorageClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

/**
 * D-404 — pictures and documents kept in MinIO, so that they survive a redeployment of the application (the disk of
 * the container does not).
 *
 * <p>The files are checked exactly like on disk ({@link LocalFileStorageAdapter#check}); the stored path and the way it
 * is served do not change ({@code uploads/images/<name>} for the pictures shown to the other party,
 * {@code api/v1/gofp/files/private/<name>} for the identity documents), so no client changes. Two buckets: one for the
 * pictures, one for the documents (never served as static files).
 *
 * <p>MinIO never makes an upload fail: when it cannot be reached, the file goes to disk as before (a warning is logged)
 * and MinIO is left alone for {@code tnt.gofp.upload.minio.retry-after-seconds}. A read looks in MinIO, then on disk, so
 * that the files stored before the switch keep being served.
 */
@Slf4j
@Primary
@Component
@ConditionalOnProperty(prefix = "tnt.gofp.upload.minio", name = "enabled", havingValue = "true")
public class MinioFileStorageAdapter implements FileStoragePort {

    /** A MinIO that does not answer must not hold an upload or a page of pictures for long. */
    private static final Duration PATIENCE = Duration.ofSeconds(8);
    private static final Pattern SAFE_NAME = Pattern.compile("[A-Za-z0-9_-]{1,64}\\.(jpg|png|webp|pdf)");

    private final IObjectStorageClient minio;
    private final LocalFileStorageAdapter disk;
    private final String publicBucket;
    private final String privateBucket;
    private final long retryAfterMillis;

    private volatile boolean bucketsReady;
    private final AtomicLong downUntil = new AtomicLong();

    public MinioFileStorageAdapter(IObjectStorageClient minio, LocalFileStorageAdapter disk,
                                   @Value("${tnt.gofp.upload.minio.public-bucket:tnt-gofp-images}") String publicBucket,
                                   @Value("${tnt.gofp.upload.minio.private-bucket:tnt-gofp-private}") String privateBucket,
                                   @Value("${tnt.gofp.upload.minio.retry-after-seconds:60}") long retryAfterSeconds) {
        this.minio = minio;
        this.disk = disk;
        this.publicBucket = publicBucket;
        this.privateBucket = privateBucket;
        this.retryAfterMillis = Math.max(1, retryAfterSeconds) * 1000L;
    }

    // ── writes ────────────────────────────────────────────────────────────────

    @Override
    public Mono<String> saveBase64Image(String base64Image, String prefix) {
        if (base64Image == null || base64Image.isBlank()) {
            return Mono.just("");
        }
        return Mono.fromCallable(() -> disk.decodeBase64(base64Image))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(bytes -> persist(bytes, prefix));
    }

    @Override
    public Mono<String> saveBytes(byte[] bytes, String prefix, String extension) {
        if (bytes == null || bytes.length == 0) {
            return Mono.just("");
        }
        return persist(bytes, prefix);
    }

    @Override
    public Mono<String> saveFilePart(FilePart filePart, String prefix) {
        return disk.readPart(filePart).flatMap(bytes -> persist(bytes, prefix));
    }

    private Mono<String> persist(byte[] bytes, String prefix) {
        LocalFileStorageAdapter.Checked checked;
        try {
            checked = disk.check(bytes, prefix);
        } catch (RuntimeException refused) {
            return Mono.error(refused);
        }
        String bucket = checked.priv() ? privateBucket : publicBucket;
        Mono<String> toDisk = Mono.defer(() -> disk.saveBytes(bytes, prefix, null));
        if (isDown()) {
            return toDisk;
        }
        return ensureBuckets()
                .then(Mono.defer(() -> minio.upload(bucket, checked.filename(), bytes, checked.contentType())))
                .timeout(PATIENCE)
                .thenReturn(checked.url())
                .onErrorResume(e -> {
                    markDown(e);
                    return toDisk;
                });
    }

    @Override
    public Mono<Boolean> deleteFile(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return Mono.just(false);
        }
        String name = filePath.substring(filePath.lastIndexOf('/') + 1);
        if (!SAFE_NAME.matcher(name).matches()) {
            return Mono.just(false);
        }
        Mono<Boolean> inMinio = isDown() ? Mono.just(false)
                : removeFrom(publicBucket, name).zipWith(removeFrom(privateBucket, name), (a, b) -> a || b);
        return inMinio.zipWith(disk.deleteFile(filePath).onErrorReturn(false), (a, b) -> a || b);
    }

    private Mono<Boolean> removeFrom(String bucket, String name) {
        return ensureBuckets().then(Mono.defer(() -> minio.exists(bucket, name)))
                .flatMap(found -> found ? minio.delete(bucket, name).thenReturn(true) : Mono.just(false))
                .timeout(PATIENCE)
                .onErrorResume(e -> {
                    markDown(e);
                    return Mono.just(false);
                });
    }

    // ── reads ─────────────────────────────────────────────────────────────────

    @Override
    public Mono<StoredFile> openPublic(String filename) {
        if (filename == null || PRIVATE_PREFIXES.stream().anyMatch(p -> filename.startsWith(p + "_"))
                || !SAFE_NAME.matcher(filename).matches()) {
            return Mono.empty(); // identity documents are never public, whatever the bucket
        }
        return fromMinio(publicBucket, filename).switchIfEmpty(Mono.defer(() -> disk.openPublic(filename)));
    }

    @Override
    public Mono<StoredFile> openPrivate(String filename) {
        if (filename == null || !SAFE_NAME.matcher(filename).matches()) {
            return Mono.empty();
        }
        return fromMinio(privateBucket, filename)
                // like on disk, the public zone holds the identity files of before the split
                .switchIfEmpty(Mono.defer(() -> fromMinio(publicBucket, filename)))
                .switchIfEmpty(Mono.defer(() -> disk.openPrivate(filename)));
    }

    private Mono<StoredFile> fromMinio(String bucket, String filename) {
        if (isDown()) {
            return Mono.empty();
        }
        return ensureBuckets()
                .then(Mono.defer(() -> minio.exists(bucket, filename)))
                .flatMap(found -> found ? minio.download(bucket, filename) : Mono.<byte[]>empty())
                .timeout(PATIENCE)
                .map(bytes -> {
                    String ext = LocalFileStorageAdapter.extensionOf(bytes);
                    return new StoredFile(bytes, LocalFileStorageAdapter.contentTypeOf(ext == null ? "" : ext));
                })
                .onErrorResume(e -> {
                    markDown(e);
                    return Mono.empty();
                });
    }

    // ── availability ──────────────────────────────────────────────────────────

    private Mono<Void> ensureBuckets() {
        if (bucketsReady) {
            return Mono.empty();
        }
        return Mono.defer(() -> minio.ensureBucketExists(publicBucket)
                .then(Mono.defer(() -> minio.ensureBucketExists(privateBucket)))
                .doOnSuccess(v -> bucketsReady = true));
    }

    private boolean isDown() {
        return System.currentTimeMillis() < downUntil.get();
    }

    private void markDown(Throwable cause) {
        downUntil.set(System.currentTimeMillis() + retryAfterMillis);
        log.warn("MinIO is not usable ({}): files go to and come from the disk for {} s", cause.getMessage(),
                retryAfterMillis / 1000);
    }
}
