package com.yowyob.tiibntick.core.media.adapter.in.rest;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.media.domain.MediaFileId;
import com.yowyob.tiibntick.core.media.domain.MediaType;
import com.yowyob.tiibntick.core.media.port.inbound.IUploadMediaUseCase;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.UUID;

/**
 * REST adapter consumed by tnt-agency {@code MediaCoreClient}.
 */
@RestController
@RequestMapping("/api/v1/media")
public class MediaRestController {

    private static final int DEFAULT_TTL_SECONDS = 3600;
    /** Longest validity of a signed download link (audit 2026-12-25, F1): a link is a short-lived courtesy. */
    static final int MAX_DOWNLOAD_TTL_SECONDS = 900;
    /** Permissions of the staff who may read a file they did not upload (identity review, support). */
    private static final java.util.Set<String> STAFF_READERS = java.util.Set.of("actor:approve", "delivery-admin:read");

    @org.springframework.beans.factory.annotation.Value("${tnt.media.max-upload-bytes:10485760}")
    private int maxUploadBytes = 10 * 1024 * 1024;

    private final IUploadMediaUseCase uploadUseCase;

    public MediaRestController(IUploadMediaUseCase uploadUseCase) {
        this.uploadUseCase = uploadUseCase;
    }

    @PostMapping(value = "/upload", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<UploadResponse> upload(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserId,
            @RequestParam("mediaType") String mediaType,
            @RequestParam(value = "category", required = false) String category,
            @RequestPart("file") FilePart file) {
        // the owner of a file is the authenticated caller, never an id written in a header (audit F1)
        String userId = currentUser.userId() != null ? currentUser.userId().toString() : headerUserId;
        MediaType type = resolveMediaType(mediaType, category);
        String mimeType = file.headers().getContentType() != null
                ? file.headers().getContentType().toString()
                : org.springframework.http.MediaType.APPLICATION_OCTET_STREAM_VALUE;
        return DataBufferUtils.join(file.content(), maxUploadBytes)
                .onErrorMap(org.springframework.core.io.buffer.DataBufferLimitException.class,
                        e -> new org.springframework.web.server.ResponseStatusException(
                                org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE,
                                "The file is larger than " + maxUploadBytes + " bytes"))
                .map(buffer -> {
                    byte[] bytes = new byte[buffer.readableByteCount()];
                    buffer.read(bytes);
                    DataBufferUtils.release(buffer);
                    return bytes;
                })
                .flatMap(data -> uploadUseCase.upload(
                                currentUser.tenantId().toString(),
                                userId,
                                type,
                                mimeType,
                                file.filename(),
                                data,
                                false)
                        .flatMap(media -> uploadUseCase.generatePresignedUrl(media.getId(), DEFAULT_TTL_SECONDS)
                                .map(url -> new UploadResponse(
                                        media.getId().getValue(),
                                        media.getStorageKey(),
                                        mimeType,
                                        media.getSizeBytes(),
                                        url))));
    }

    @GetMapping("/{mediaId}/download-url")
    public Mono<DownloadUrlResponse> downloadUrl(
            @PathVariable UUID mediaId,
            @RequestParam(defaultValue = "900") int ttlSeconds,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        int ttl = Math.min(Math.max(ttlSeconds, 1), MAX_DOWNLOAD_TTL_SECONDS);
        return uploadUseCase.findFile(MediaFileId.of(mediaId))
                .switchIfEmpty(Mono.error(new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Media not found")))
                .flatMap(file -> mayRead(file, currentUser)
                        ? uploadUseCase.generatePresignedUrl(MediaFileId.of(mediaId), ttl)
                                .map(url -> new DownloadUrlResponse(url, ttl))
                        // 404, not 403: the existence of a file of someone else is not confirmed
                        : Mono.<DownloadUrlResponse>error(new org.springframework.web.server.ResponseStatusException(
                                org.springframework.http.HttpStatus.NOT_FOUND, "Media not found")));
    }

    /** Same tenant, and the uploader or a staff reader (identity review, support): audit 2026-12-25, F1. */
    static boolean mayRead(com.yowyob.tiibntick.core.media.domain.MediaFile file, TntUserIdentity who) {
        if (who == null || who.userId() == null || who.tenantId() == null || file.getTenantId() == null
                || !file.getTenantId().equals(who.tenantId().toString())) {
            return false;
        }
        return who.userId().toString().equals(file.getOwnerUserId())
                || who.permissions().stream().anyMatch(STAFF_READERS::contains);
    }

    /** Streams a file of the caller's tenant (images shown in the portals). */
    @GetMapping("/{mediaId}/content")
    public Mono<ResponseEntity<byte[]>> content(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable UUID mediaId) {
        return uploadUseCase.loadContent(MediaFileId.of(mediaId), currentUser.tenantId().toString())
                .map(content -> ResponseEntity.ok()
                        .contentType(parseContentType(content.mimeType()))
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePrivate())
                        .body(content.data()))
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    private static org.springframework.http.MediaType parseContentType(String mimeType) {
        try {
            return org.springframework.http.MediaType.parseMediaType(mimeType);
        } catch (RuntimeException e) {
            return org.springframework.http.MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    private static MediaType resolveMediaType(String mediaType, String category) {
        if (mediaType == null || mediaType.isBlank()) {
            return MediaType.KYC_DOCUMENT;
        }
        try {
            return MediaType.valueOf(mediaType.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            if ("proof".equalsIgnoreCase(category) || "delivery".equalsIgnoreCase(category)) {
                return MediaType.DELIVERY_PROOF_PHOTO;
            }
            return MediaType.KYC_DOCUMENT;
        }
    }

    public record UploadResponse(
            UUID mediaId,
            String storageKey,
            String mimeType,
            long sizeBytes,
            String downloadUrl) {}

    public record DownloadUrlResponse(String url, int ttlSeconds) {}
}
