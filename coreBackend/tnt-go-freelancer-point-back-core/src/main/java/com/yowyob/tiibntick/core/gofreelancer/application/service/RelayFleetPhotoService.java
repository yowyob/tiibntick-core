package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.FileStoragePort;
import com.yowyob.tiibntick.core.resource.domain.model.Vehicle;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * D-406 — the pictures of a vehicle of a relay point's fleet: at most {@link Vehicle#MAX_PHOTOS}, JPEG or PNG. The caller
 * must be allowed to write on the fleet of his own current relay point ({@link RelayFleetService}); a vehicle of another
 * point is "not found".
 */
@Service
public class RelayFleetPhotoService {

    private final RelayFleetService fleet;
    private final FileStoragePort storage;
    private final long maxBytes;

    public RelayFleetPhotoService(RelayFleetService fleet, FileStoragePort storage,
                                  @Value("${tnt.gofp.upload.max-bytes:5242880}") long maxBytes) {
        this.fleet = fleet;
        this.storage = storage;
        this.maxBytes = maxBytes;
    }

    /** Adds one picture; 400 when the vehicle already has the maximum, 415 when it is not a JPEG/PNG, 413 when too big. */
    public Mono<Vehicle> add(TntSecurityContext ctx, UUID vehicleId, FilePart file) {
        if (file == null) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "file is required"));
        }
        return fleet.vehicleOfPoint(ctx, vehicleId).flatMap(vehicle -> {
            if (vehicle.photoUrls().size() >= Vehicle.MAX_PHOTOS) {
                return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "A vehicle has at most " + Vehicle.MAX_PHOTOS + " pictures"));
            }
            return readImage(file)
                    .flatMap(img -> storage.saveBytes(img.bytes(), "vehicule", img.extension()))
                    .flatMap(path -> {
                        if (path == null || path.isBlank()) {
                            return Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                                    "The picture could not be stored"));
                        }
                        List<String> all = new ArrayList<>(vehicle.photoUrls());
                        all.add(path);
                        // a refused change must not leave the file behind
                        return fleet.replacePhotos(ctx, vehicleId, all)
                                .onErrorResume(e -> storage.deleteFile(path).onErrorReturn(false).then(Mono.error(e)));
                    });
        });
    }

    /** Removes one picture named by its file name, then deletes the file; 404 when the vehicle has no such picture. */
    public Mono<Vehicle> remove(TntSecurityContext ctx, UUID vehicleId, String fileName) {
        return fleet.vehicleOfPoint(ctx, vehicleId).flatMap(vehicle -> {
            String gone = vehicle.photoUrls().stream().filter(u -> named(u, fileName)).findFirst().orElse(null);
            if (gone == null) {
                return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown picture: " + fileName));
            }
            List<String> rest = new ArrayList<>(vehicle.photoUrls());
            rest.remove(gone);
            return fleet.replacePhotos(ctx, vehicleId, rest)
                    .flatMap(saved -> storage.deleteFile(gone).onErrorReturn(false).thenReturn(saved));
        });
    }

    private static boolean named(String url, String fileName) {
        return url != null && fileName != null && !fileName.isBlank()
                && url.substring(url.lastIndexOf('/') + 1).equals(fileName);
    }

    private record Image(byte[] bytes, String extension) { }

    private Mono<Image> readImage(FilePart file) {
        return DataBufferUtils.join(file.content(), (int) Math.min(maxBytes, Integer.MAX_VALUE))
                .map(buf -> {
                    byte[] bytes = new byte[buf.readableByteCount()];
                    buf.read(bytes);
                    DataBufferUtils.release(buf);
                    return bytes;
                })
                .onErrorMap(DataBufferLimitException.class, e -> new ResponseStatusException(
                        HttpStatus.PAYLOAD_TOO_LARGE, "A vehicle picture is at most " + maxBytes + " bytes"))
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty file")))
                .flatMap(bytes -> {
                    String ext = CourierVehicleService.imageExtension(bytes);
                    if (ext == null) {
                        return Mono.error(new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                                "A vehicle picture must be a JPEG or PNG image"));
                    }
                    return Mono.just(new Image(bytes, ext));
                });
    }
}
