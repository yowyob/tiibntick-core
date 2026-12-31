package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.RelayPointVisualsRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.FileStoragePort;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayPointVisuals;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * D-403 — the pictures of a relay point: at most {@link RelayPointVisuals#MAX_PHOTOS} in all (the storefront and shop
 * photos count), JPEG or PNG, shown to the senders choosing a relay point. The storefront and shop photos keep their
 * own upload routes; this service adds to and removes from the rest of the gallery.
 */
@Service
public class RelayPointPhotoService {

    private final RelayPointVisualsRepository visuals;
    private final FileStoragePort storage;
    private final long maxBytes;

    public RelayPointPhotoService(RelayPointVisualsRepository visuals, FileStoragePort storage,
                                  @Value("${tnt.gofp.upload.max-bytes:5242880}") long maxBytes) {
        this.visuals = visuals;
        this.storage = storage;
        this.maxBytes = maxBytes;
    }

    /** Adds one picture to the gallery; 400 when the relay point already has the maximum. */
    public Mono<RelayPointVisuals> add(UUID coreRelayPointId, FilePart file) {
        if (file == null) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "file is required"));
        }
        return visuals.findByCoreRelayPointId(coreRelayPointId)
                .switchIfEmpty(Mono.fromSupplier(() -> RelayPointVisuals.builder()
                        .id(UUID.randomUUID()).coreRelayPointId(coreRelayPointId).build()))
                .flatMap(v -> {
                    if (v.photoUrlList().size() >= RelayPointVisuals.MAX_PHOTOS) {
                        return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                "A relay point has at most " + RelayPointVisuals.MAX_PHOTOS + " pictures"));
                    }
                    return readImage(file)
                            .flatMap(img -> storage.saveBytes(img.bytes(), "point", img.extension()))
                            .flatMap(path -> {
                                if (path == null || path.isBlank()) {
                                    return Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                                            "The picture could not be stored"));
                                }
                                List<String> gallery = gallery(v);
                                gallery.add(path);
                                v.setGalleryPhotoUrls(String.join("\n", gallery));
                                return visuals.save(v);
                            });
                });
    }

    /**
     * Removes one picture, named by its file name, from the gallery or from the storefront/shop slot, then deletes
     * the file. Unknown name → {@link IllegalArgumentException} (404 at the edge).
     */
    public Mono<RelayPointVisuals> remove(UUID coreRelayPointId, String fileName) {
        return visuals.findByCoreRelayPointId(coreRelayPointId)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("No picture for this relay point")))
                .flatMap(v -> {
                    String removed = null;
                    if (named(v.getStorefrontPhotoUrl(), fileName)) {
                        removed = v.getStorefrontPhotoUrl();
                        v.setStorefrontPhotoUrl(null);
                    } else if (named(v.getShopPhotoUrl(), fileName)) {
                        removed = v.getShopPhotoUrl();
                        v.setShopPhotoUrl(null);
                    } else {
                        List<String> gallery = gallery(v);
                        for (String u : gallery) {
                            if (named(u, fileName)) {
                                removed = u;
                                break;
                            }
                        }
                        if (removed != null) {
                            gallery.remove(removed);
                            v.setGalleryPhotoUrls(gallery.isEmpty() ? null : String.join("\n", gallery));
                        }
                    }
                    if (removed == null) {
                        return Mono.error(new IllegalArgumentException("Unknown picture: " + fileName));
                    }
                    String gone = removed;
                    return visuals.save(v)
                            .flatMap(saved -> storage.deleteFile(gone).onErrorReturn(false).thenReturn(saved));
                });
    }

    /** The pictures of many relay points (by hub id), one read; a point without picture is simply absent. */
    public Mono<Map<UUID, List<String>>> photosOf(Collection<UUID> coreRelayPointIds) {
        List<UUID> ids = coreRelayPointIds == null ? List.of()
                : coreRelayPointIds.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Mono.just(Map.of());
        }
        return visuals.findByCoreRelayPointIdIn(ids)
                .collect(HashMap<UUID, List<String>>::new, (m, v) -> {
                    List<String> urls = v.photoUrlList();
                    if (!urls.isEmpty()) m.put(v.getCoreRelayPointId(), urls);
                })
                .map(m -> (Map<UUID, List<String>>) m)
                .onErrorReturn(Map.of());
    }

    private static List<String> gallery(RelayPointVisuals v) {
        List<String> out = new ArrayList<>();
        if (v.getGalleryPhotoUrls() != null) {
            for (String line : v.getGalleryPhotoUrls().split("\n")) {
                if (!line.isBlank()) out.add(line.trim());
            }
        }
        return out;
    }

    private static boolean named(String url, String fileName) {
        return url != null && fileName != null && !fileName.isBlank()
                && url.substring(url.lastIndexOf('/') + 1).equals(fileName);
    }

    record Image(byte[] bytes, String extension) { }

    private Mono<Image> readImage(FilePart file) {
        return DataBufferUtils.join(file.content(), (int) Math.min(maxBytes, Integer.MAX_VALUE))
                .map(buf -> {
                    byte[] bytes = new byte[buf.readableByteCount()];
                    buf.read(bytes);
                    DataBufferUtils.release(buf);
                    return bytes;
                })
                .onErrorMap(DataBufferLimitException.class, e -> new ResponseStatusException(
                        HttpStatus.PAYLOAD_TOO_LARGE, "A relay point picture is at most " + maxBytes + " bytes"))
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty file")))
                .flatMap(bytes -> {
                    String ext = CourierVehicleService.imageExtension(bytes);
                    if (ext == null) {
                        return Mono.error(new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                                "A relay point picture must be a JPEG or PNG image"));
                    }
                    return Mono.just(new Image(bytes, ext));
                });
    }
}
