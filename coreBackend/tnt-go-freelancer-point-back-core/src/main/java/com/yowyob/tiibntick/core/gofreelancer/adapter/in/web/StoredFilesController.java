package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.service.GofpFileUploadService;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.FileStoragePort;
import com.yowyob.tiibntick.core.gofreelancer.application.service.SelfOrAdmin;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Serves the stored files (audit 2026-12-25, F2).
 *
 * <ul>
 *   <li>{@code GET /uploads/images/{file}} — the pictures shown to the other party (profile photo, vehicle, relay point,
 *       parcel), public like before; identity documents are refused even when an old one still sits in that folder;</li>
 *   <li>{@code GET /api/v1/gofp/files/private/{file}} — identity documents, for the courier they belong to and for
 *       staff holding {@code gofp-admin:read}.</li>
 * </ul>
 * Files are sent with the type deduced from their content, {@code nosniff} and a sandboxing policy: whatever was
 * stored cannot run in the origin of the API.
 */
@RestController
@RequiredArgsConstructor
public class StoredFilesController {

    private final FileStoragePort storage;
    private final GofpFileUploadService uploads;

    @GetMapping("/uploads/images/{filename:.+}")
    public Mono<ResponseEntity<byte[]>> publicFile(@PathVariable String filename) {
        return storage.openPublic(filename).map(StoredFilesController::inline)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @GetMapping("/api/v1/gofp/files/private/{filename:.+}")
    public Mono<ResponseEntity<byte[]>> privateFile(@PathVariable String filename,
                                                    @CurrentUser(required = false) TntSecurityContext ctx) {
        if (SelfOrAdmin.callerId(ctx) == null) {
            return Mono.error(new AccessDeniedException("An authenticated user is required"));
        }
        Mono<Boolean> allowed = ctx.hasPermission("gofp-admin", "read") || SelfOrAdmin.isAdmin(ctx)
                ? Mono.just(true)
                : uploads.ownerOfPrivateFile(filename)
                        .map(owner -> SelfOrAdmin.isSelf(owner, ctx))
                        .defaultIfEmpty(false);
        return allowed.flatMap(ok -> ok
                ? storage.openPrivate(filename).map(StoredFilesController::inline)
                        .defaultIfEmpty(ResponseEntity.notFound().build())
                // the same answer as for a missing file would hide the 403 from the owner: be explicit
                : Mono.error(new AccessDeniedException("This document belongs to someone else")));
    }

    private static ResponseEntity<byte[]> inline(FileStoragePort.StoredFile f) {
        return ResponseEntity.status(HttpStatus.OK)
                .contentType(MediaType.parseMediaType(f.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "default-src 'none'; sandbox")
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                .body(f.bytes());
    }
}
