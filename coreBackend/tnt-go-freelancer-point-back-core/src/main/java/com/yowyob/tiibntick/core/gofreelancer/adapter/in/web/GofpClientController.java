package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpClient;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.client.ClientStatus;
import com.yowyob.tiibntick.core.tp.domain.model.enums.LoyaltyTier;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.GofpClientUseCase;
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
 * REST controller for GofpClient management.
 *
 * Base path: /api/v1/gofp/clients
 *
 * <p>Audit 2026-12-25 (F1): every route is reserved to {@code gofp-admin} except the read of one's own row.
 *
 * @author François-Charles ATANGA
 */
@RestController
@RequestMapping("/api/v1/gofp/clients")
@RequiredArgsConstructor
public class GofpClientController {

    private final GofpClientUseCase clientUseCase;

    @RequirePermission(resource = "gofp-admin", action = "manage")
    @PostMapping
    public Mono<ResponseEntity<GofpClient>> createOrUpdate(@RequestBody GofpClient client) {
        return clientUseCase.createOrUpdate(client)
                .map(saved -> ResponseEntity.status(HttpStatus.CREATED).body(saved))
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.badRequest().build()));
    }

    @RequirePermission(resource = "gofp-admin", action = "read")
    @GetMapping("/{id}")
    public Mono<ResponseEntity<GofpClient>> getById(@PathVariable UUID id) {
        return clientUseCase.findById(id)
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    @RequirePermission(resource = "gofp-admin", action = "read")
    @GetMapping("/by-core-client/{coreClientId}")
    public Mono<ResponseEntity<GofpClient>> getByCoreClientId(@PathVariable UUID coreClientId) {
        return clientUseCase.findByCoreClientId(coreClientId)
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    /** Self or administrator: a client reads its own row, never another's (audit F1). */
    @GetMapping("/by-core-user/{coreUserId}")
    public Mono<ResponseEntity<GofpClient>> getByCoreUserId(@PathVariable UUID coreUserId,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return SelfOrAdmin.run(coreUserId, ctx, () -> clientUseCase.findByCoreUserId(coreUserId))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    @RequirePermission(resource = "gofp-admin", action = "read")
    @GetMapping
    public Flux<GofpClient> getAll() {
        return clientUseCase.findAll();
    }

    @RequirePermission(resource = "gofp-admin", action = "read")
    @GetMapping("/by-status/{status}")
    public Flux<GofpClient> getByStatus(@PathVariable ClientStatus status) {
        return clientUseCase.findByStatus(status);
    }

    @RequirePermission(resource = "gofp-admin", action = "manage")
    @PatchMapping("/{id}/status")
    public Mono<ResponseEntity<GofpClient>> updateStatus(
            @PathVariable UUID id,
            @RequestParam ClientStatus status) {
        return clientUseCase.updateStatus(id, status)
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    @RequirePermission(resource = "gofp-admin", action = "manage")
    @PatchMapping("/{id}/loyalty")
    public Mono<ResponseEntity<GofpClient>> updateLoyalty(
            @PathVariable UUID id,
            @RequestParam LoyaltyTier loyaltyStatus) {
        return clientUseCase.updateLoyaltyStatus(id, loyaltyStatus)
                .map(ResponseEntity::ok)
                // the tier is derived from the points of the core loyalty account: it cannot be set by hand
                .onErrorResume(e -> e.getClass() == IllegalStateException.class,
                        e -> Mono.just(ResponseEntity.status(HttpStatus.CONFLICT).build()))
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    /**
     * Deprecated (lot L3, C4): no-op answering 200 with the client. Completed deliveries are credited by the core
     * (once per delivery); this route is kept so that current mobile builds do not fail, and goes at the closure.
     */
    @Deprecated
    @RequirePermission(resource = "gofp-admin", action = "manage")
    @PostMapping("/by-core-client/{coreClientId}/record-order")
    public Mono<ResponseEntity<GofpClient>> recordOrder(@PathVariable UUID coreClientId) {
        return clientUseCase.recordOrder(coreClientId)
                .map(c -> ResponseEntity.ok().header("Deprecation", "true").body(c))
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    @RequirePermission(resource = "gofp-admin", action = "manage")
    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Void>> delete(@PathVariable UUID id) {
        return clientUseCase.delete(id)
                .then(Mono.just(ResponseEntity.noContent().<Void>build()));
    }
}
