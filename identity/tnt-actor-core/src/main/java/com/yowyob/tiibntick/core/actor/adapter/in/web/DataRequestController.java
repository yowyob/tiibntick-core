package com.yowyob.tiibntick.core.actor.adapter.in.web;

import com.yowyob.tiibntick.core.actor.application.service.DataSubjectRightsService;
import com.yowyob.tiibntick.core.actor.application.service.DataSubjectRightsService.Request;
import com.yowyob.tiibntick.core.actor.application.service.DataSubjectRightsService.RightsException;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Rights of persons over their data (D-375, law 2024/017): the person's own requests, and their decision by the
 * platform administrator ({@code user:sanction}, granted to no role) with a reason of at least 10 characters.
 */
@RestController
@Tag(name = "Person registry", description = "Export and erasure of a person's data")
public class DataRequestController {

    public record AskRequest(String kind) { }

    public record DecisionRequest(Boolean approve, String note) { }

    private final DataSubjectRightsService rights;

    public DataRequestController(DataSubjectRightsService rights) {
        this.rights = rights;
    }

    @PostMapping("/api/v1/users/me/data-requests")
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ask for an export (EXPORT) or the erasure (ERASURE) of my data; decided within 30 days")
    public Mono<Request> ask(@Parameter(hidden = true) @CurrentUser TntUserIdentity me, @RequestBody AskRequest body) {
        return rights.ask(me.tenantId(), me.userId(), body == null ? null : body.kind());
    }

    @GetMapping("/api/v1/users/me/data-requests")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "My requests")
    public Flux<Request> mine(@Parameter(hidden = true) @CurrentUser TntUserIdentity me) {
        return rights.mine(me.userId());
    }

    @GetMapping(value = "/api/v1/users/me/data-requests/{id}/export", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "The export of a completed EXPORT request (404 for anyone else's or an undecided one)")
    public Mono<ResponseEntity<String>> export(@Parameter(hidden = true) @CurrentUser TntUserIdentity me, @PathVariable UUID id) {
        return rights.exportOf(me.userId(), id).map(ResponseEntity::ok).defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @GetMapping("/api/v1/admin/data-requests")
    @RequirePermission(resource = "user", action = "read")
    @Operation(summary = "Requests of persons, soonest deadline first (overdue ones are flagged)")
    public Flux<Request> list(@RequestParam(required = false) String status) {
        return rights.list(status);
    }

    @PostMapping("/api/v1/admin/data-requests/{id}/decision")
    @RequirePermission(resource = "user", action = "sanction")
    @Operation(summary = "Approve (runs the export or the erasure) or refuse a request, with a reason")
    public Mono<Request> decide(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin, @PathVariable UUID id,
                                @RequestBody DecisionRequest body) {
        if (body == null || body.approve() == null) {
            return Mono.error(new RightsException("approve (true/false) is required", false, false));
        }
        return rights.decide(id, body.approve(), body.note(), admin.userId());
    }

    @ExceptionHandler(RightsException.class)
    public Mono<ProblemDetail> rights(RightsException e) {
        return Mono.just(ProblemDetail.forStatusAndDetail(
                e.notFound ? HttpStatus.NOT_FOUND : e.conflict ? HttpStatus.CONFLICT : HttpStatus.BAD_REQUEST, e.getMessage()));
    }
}
