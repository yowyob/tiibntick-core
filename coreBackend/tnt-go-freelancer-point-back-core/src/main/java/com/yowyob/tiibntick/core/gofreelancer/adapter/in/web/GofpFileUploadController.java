package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.gofreelancer.application.service.GofpFileUploadService;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST controller for file uploads.
 *
 * <p>All endpoints consume {@code multipart/form-data} with a single {@code file} part.
 * Files are stored locally and the URL is immediately persisted in the relevant entity.
 *
 * <p>Download: files are served statically at {@code GET /uploads/{filename}}.
 *
 * @author François-Charles ATANGA
 */
@RestController
@RequestMapping("/api/v1/gofp/files")
@RequiredArgsConstructor
public class GofpFileUploadController {

    private final GofpFileUploadService uploadService;
    /** Lot C-49: the photos of a relay point are uploaded by its owner or by staff. */
    private final com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointAccessGuard relayPointGuard;
    /** Lot C-54: the photos of a vehicle are uploaded by its courier or by staff (open before). */
    private final com.yowyob.tiibntick.core.gofreelancer.application.service.CourierVehicleService vehicleGuard;
    /** D-403: the other pictures of a relay point (six in all, the storefront and shop photos included). */
    private final com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointPhotoService relayPhotos;

    // ── User profile photo ────────────────────────────────────────────────────

    /**
     * Upload or replace the profile photo of a user.
     * POST /api/v1/gofp/files/users/{coreUserId}/profile-photo
     */
    @PostMapping(value = "/users/{coreUserId}/profile-photo",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<GofpUser>> uploadProfilePhoto(
            @PathVariable UUID coreUserId,
            @RequestPart("file") FilePart file,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return com.yowyob.tiibntick.core.gofreelancer.application.service.SelfOrAdmin.run(coreUserId, ctx,
                        () -> uploadService.uploadProfilePhoto(coreUserId, file))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    // ── Freelancer onboarding docs ────────────────────────────────────────────

    /**
     * POST /api/v1/gofp/files/freelancers/{freelancerId}/cni-recto
     */
    @PostMapping(value = "/freelancers/{freelancerId}/cni-recto",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<FreelancerOnboardingDocs>> uploadCniRecto(
            @PathVariable UUID freelancerId,
            @RequestPart("file") FilePart file,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return vehicleGuard.requireSelfOrStaff(freelancerId, ctx)
                .flatMap(ownId -> uploadService.uploadCniRecto(ownId, file))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    /**
     * POST /api/v1/gofp/files/freelancers/{freelancerId}/cni-verso
     */
    @PostMapping(value = "/freelancers/{freelancerId}/cni-verso",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<FreelancerOnboardingDocs>> uploadCniVerso(
            @PathVariable UUID freelancerId,
            @RequestPart("file") FilePart file,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return vehicleGuard.requireSelfOrStaff(freelancerId, ctx)
                .flatMap(ownId -> uploadService.uploadCniVerso(ownId, file))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    /**
     * POST /api/v1/gofp/files/freelancers/{freelancerId}/nui-photo
     */
    @PostMapping(value = "/freelancers/{freelancerId}/nui-photo",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<FreelancerOnboardingDocs>> uploadNuiPhoto(
            @PathVariable UUID freelancerId,
            @RequestPart("file") FilePart file,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return vehicleGuard.requireSelfOrStaff(freelancerId, ctx)
                .flatMap(ownId -> uploadService.uploadNuiPhoto(ownId, file))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    /**
     * POST /api/v1/gofp/files/freelancers/{freelancerId}/photo-card
     */
    @PostMapping(value = "/freelancers/{freelancerId}/photo-card",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<FreelancerOnboardingDocs>> uploadPhotoCard(
            @PathVariable UUID freelancerId,
            @RequestPart("file") FilePart file,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return vehicleGuard.requireSelfOrStaff(freelancerId, ctx)
                .flatMap(ownId -> uploadService.uploadPhotoCard(ownId, file))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    /**
     * POST /api/v1/gofp/files/freelancers/{freelancerId}/commercial-register
     */
    @PostMapping(value = "/freelancers/{freelancerId}/commercial-register",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<FreelancerOnboardingDocs>> uploadCommercialRegister(
            @PathVariable UUID freelancerId,
            @RequestPart("file") FilePart file,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return vehicleGuard.requireSelfOrStaff(freelancerId, ctx)
                .flatMap(ownId -> uploadService.uploadCommercialRegister(ownId, file))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    // ── Vehicle photos ────────────────────────────────────────────────────────

    /**
     * POST /api/v1/gofp/files/freelancers/{freelancerId}/vehicle/front-photo
     */
    @PostMapping(value = "/freelancers/{freelancerId}/vehicle/front-photo",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<FreelancerVehicle>> uploadVehicleFrontPhoto(
            @PathVariable UUID freelancerId,
            @RequestPart("file") FilePart file,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return vehicleGuard.requireSelfOrStaff(freelancerId, ctx)
                .flatMap(ownId -> uploadService.uploadVehicleFrontPhoto(ownId, file))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    /**
     * POST /api/v1/gofp/files/freelancers/{freelancerId}/vehicle/back-photo
     */
    @PostMapping(value = "/freelancers/{freelancerId}/vehicle/back-photo",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<FreelancerVehicle>> uploadVehicleBackPhoto(
            @PathVariable UUID freelancerId,
            @RequestPart("file") FilePart file,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return vehicleGuard.requireSelfOrStaff(freelancerId, ctx)
                .flatMap(ownId -> uploadService.uploadVehicleBackPhoto(ownId, file))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    // ── Relay point visuals ───────────────────────────────────────────────────

    /**
     * POST /api/v1/gofp/files/relay-points/{coreRelayPointId}/storefront-photo
     */
    @PostMapping(value = "/relay-points/{coreRelayPointId}/storefront-photo",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<RelayPointVisuals>> uploadStorefrontPhoto(
            @PathVariable UUID coreRelayPointId,
            @RequestPart("file") FilePart file,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return relayPointGuard.requireOwnerOrStaff(coreRelayPointId, ctx)
                .flatMap(rp -> uploadService.uploadStorefrontPhoto(rp.getCoreRelayPointId(), file))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    /**
     * POST /api/v1/gofp/files/relay-points/{coreRelayPointId}/shop-photo
     */
    @PostMapping(value = "/relay-points/{coreRelayPointId}/shop-photo",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<RelayPointVisuals>> uploadShopPhoto(
            @PathVariable UUID coreRelayPointId,
            @RequestPart("file") FilePart file,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return relayPointGuard.requireOwnerOrStaff(coreRelayPointId, ctx)
                .flatMap(rp -> uploadService.uploadShopPhoto(rp.getCoreRelayPointId(), file))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    /**
     * D-403: POST /api/v1/gofp/files/relay-points/{coreRelayPointId}/photos — adds a picture (JPEG/PNG); a relay point
     * has six at most, the storefront and shop photos included (400 beyond).
     */
    @PostMapping(value = "/relay-points/{coreRelayPointId}/photos",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<RelayPointVisuals>> addRelayPointPhoto(
            @PathVariable UUID coreRelayPointId,
            @RequestPart("file") FilePart file,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return relayPointGuard.requireOwnerOrStaff(coreRelayPointId, ctx)
                .flatMap(rp -> relayPhotos.add(rp.getCoreRelayPointId(), file))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    /**
     * D-403: DELETE /api/v1/gofp/files/relay-points/{coreRelayPointId}/photos/{fileName} — removes one picture
     * (gallery, storefront or shop) by its file name.
     */
    @DeleteMapping("/relay-points/{coreRelayPointId}/photos/{fileName:.+}")
    public Mono<ResponseEntity<RelayPointVisuals>> removeRelayPointPhoto(
            @PathVariable UUID coreRelayPointId,
            @PathVariable String fileName,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return relayPointGuard.requireOwnerOrStaff(coreRelayPointId, ctx)
                .flatMap(rp -> relayPhotos.remove(rp.getCoreRelayPointId(), fileName))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    // ── Packet proof ──────────────────────────────────────────────────────────

    /**
     * POST /api/v1/gofp/files/packets/{corePacketId}/cover-image
     */
    @com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission(resource = "gofp-admin", action = "manage")
    @PostMapping(value = "/packets/{corePacketId}/cover-image",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<PacketProof>> uploadPacketCoverImage(
            @PathVariable UUID corePacketId,
            @RequestPart("file") FilePart file) {
        return uploadService.uploadPacketCoverImage(corePacketId, file)
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }
}
