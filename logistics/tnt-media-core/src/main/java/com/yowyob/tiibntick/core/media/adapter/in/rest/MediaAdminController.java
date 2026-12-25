package com.yowyob.tiibntick.core.media.adapter.in.rest;

import com.yowyob.tiibntick.core.media.domain.MediaFileId;
import com.yowyob.tiibntick.core.media.port.inbound.IUploadMediaUseCase;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Media of any tenant for the platform administration (KYC documents of the agencies under review).
 */
@RestController
@RequestMapping("/api/v1/admin/media")
@RequiredArgsConstructor
@Tag(name = "Media administration", description = "TNT_ADMIN read access to tenant media")
public class MediaAdminController {

    private final IUploadMediaUseCase uploadUseCase;

    @Operation(summary = "Content of a media file of any tenant (TNT_ADMIN)")
    @GetMapping("/{mediaId}/content")
    @RequirePermission(resource = "agency-admin", action = "read")
    public Mono<ResponseEntity<byte[]>> content(@PathVariable UUID mediaId) {
        return uploadUseCase.loadContent(MediaFileId.of(mediaId), null)
                .map(content -> ResponseEntity.ok()
                        .contentType(contentType(content.mimeType()))
                        .cacheControl(CacheControl.noStore())
                        .body(content.data()))
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    private static MediaType contentType(String mimeType) {
        try {
            return MediaType.parseMediaType(mimeType);
        } catch (RuntimeException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
