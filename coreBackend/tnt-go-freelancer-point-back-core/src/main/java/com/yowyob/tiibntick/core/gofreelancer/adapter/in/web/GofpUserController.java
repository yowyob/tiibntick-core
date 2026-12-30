package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.user.UserStatus;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.GofpUserUseCase;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.service.SelfOrAdmin;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST controller for GofpUser management.
 *
 * Base path: /api/v1/gofp/users
 *
 * <p>Audit 2026-12-25 (F1): every route is reserved to {@code gofp-admin} except the read of one's own row. A user
 * edits his own name through {@code /me}; the mobile apps never write this row directly.
 *
 * @author François-Charles ATANGA
 */
@RestController
@RequestMapping("/api/v1/gofp/users")
@RequiredArgsConstructor
public class GofpUserController {

    private final GofpUserUseCase userUseCase;

    @RequirePermission(resource = "gofp-admin", action = "manage")
    @PostMapping
    public Mono<ResponseEntity<GofpUser>> createOrUpdate(@RequestBody GofpUser user) {
        return userUseCase.createOrUpdate(user)
                .map(saved -> ResponseEntity.status(HttpStatus.CREATED).body(saved))
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.badRequest().build()));
    }

    @RequirePermission(resource = "gofp-admin", action = "read")
    @GetMapping("/{id}")
    public Mono<ResponseEntity<GofpUser>> getById(@PathVariable UUID id) {
        return userUseCase.findById(id)
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    /** Self or administrator: an account reads its own row, never another's (audit F1). */
    @GetMapping("/by-core-user/{coreUserId}")
    public Mono<ResponseEntity<GofpUser>> getByCoreUserId(@PathVariable UUID coreUserId,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return SelfOrAdmin.run(coreUserId, ctx, () -> userUseCase.findByCoreUserId(coreUserId))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    @RequirePermission(resource = "gofp-admin", action = "read")
    @GetMapping("/by-email/{email}")
    public Mono<ResponseEntity<GofpUser>> getByEmail(@PathVariable String email) {
        return userUseCase.findByEmail(email)
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    @RequirePermission(resource = "gofp-admin", action = "read")
    @GetMapping
    public Flux<GofpUser> getAll() {
        return userUseCase.findAll();
    }

    @RequirePermission(resource = "gofp-admin", action = "manage")
    @PatchMapping("/{id}/status")
    public Mono<ResponseEntity<GofpUser>> updateStatus(
            @PathVariable UUID id,
            @RequestParam UserStatus status) {
        return userUseCase.updateStatus(id, status)
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    @RequirePermission(resource = "gofp-admin", action = "manage")
    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Void>> delete(@PathVariable UUID id) {
        return userUseCase.delete(id)
                .then(Mono.just(ResponseEntity.noContent().<Void>build()));
    }
}
