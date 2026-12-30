package com.yowyob.tiibntick.core.actor.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.actor.application.service.SupportMessageService;
import com.yowyob.tiibntick.core.actor.application.service.UserStandingService;
import com.yowyob.tiibntick.core.actor.domain.exception.AccountStandingException;
import com.yowyob.tiibntick.core.actor.domain.model.SupportMessage;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.actor.domain.model.TntUserHistoryEntry;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Administration of persons (D-257 to D-263): list, file with history, sanction, reinstatement, support messages.
 * Permissions {@code user:read} and {@code user:sanction} are granted to no role: only the platform administrator.
 */
@RestController
@RequestMapping("/api/v1/admin/persons")
@Tag(name = "Person registry (administration)", description = "Standing of persons: sanctions, history, support messages")
public class UserAdminController {

    public record PersonView(UUID userId, String status, String statusReason, Instant statusSince, Instant statusUntil,
                             UUID statusDecidedBy, String identityStatus, boolean identityVerified,
                             Instant identityVerifiedAt, String identityRejection, String termsVersion,
                             Instant firstSeenAt, String firstSeenPlatform, Instant lastSeenAt, boolean kernelLinked,
                             long version) { }

    public record PersonFile(PersonView person, List<TntUserHistoryEntry> history) { }

    public record SanctionRequest(@Size(max = TntInputLimits.SHORT_TEXT) String status, @Size(max = TntInputLimits.LONG_TEXT) String reason, Instant until, Boolean immediate) { }

    public record LiftRequest(@Size(max = TntInputLimits.LONG_TEXT) String reason) { }

    public record IdentityDecisionRequest(@Size(max = TntInputLimits.MEDIUM_TEXT) String decision, @Size(max = TntInputLimits.LONG_TEXT) String reason) { }

    public record SupportMessageView(UUID id, UUID userId, String body, Instant createdAt, Instant handledAt,
                                     UUID handledBy) { }

    private final UserStandingService standing;
    private final SupportMessageService support;
    private final com.yowyob.tiibntick.core.actor.application.service.PersonIdentityService identity;
    private final ITntUserRepository users;
    private final Clock clock = Clock.systemUTC();

    public UserAdminController(UserStandingService standing, SupportMessageService support, ITntUserRepository users,
                               com.yowyob.tiibntick.core.actor.application.service.PersonIdentityService identity) {
        this.identity = identity;
        this.standing = standing;
        this.support = support;
        this.users = users;
    }

    @GetMapping
    @RequirePermission(resource = "user", action = "read")
    @Operation(summary = "List the persons of the platform (filters: status, identityStatus, userId)")
    public Flux<PersonView> list(@RequestParam(required = false) String status,
                                 @RequestParam(required = false) String identityStatus,
                                 @RequestParam(required = false) UUID userId,
                                 @RequestParam(defaultValue = "50") int limit,
                                 @RequestParam(defaultValue = "0") int offset) {
        AccountStatus filter;
        try {
            filter = status == null || status.isBlank() ? null : AccountStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return Flux.error(new AccountStandingException(AccountStandingException.Kind.INVALID, "Unknown status " + status));
        }
        return users.search(new ITntUserRepository.Search(filter,
                        identityStatus == null || identityStatus.isBlank() ? null : identityStatus.trim().toUpperCase(),
                        userId, Math.min(Math.max(limit, 1), 200), Math.max(offset, 0)))
                .map(this::view);
    }

    @GetMapping("/{userId}")
    @RequirePermission(resource = "user", action = "read")
    @Operation(summary = "A person's file with the last 100 lines of their history")
    public Mono<PersonFile> file(@PathVariable UUID userId, @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        // D-376: whoever opens a person's file leaves a line in the immutable journal
        return traceRead(admin, "READ_PERSON_FILE", "USER", userId.toString()).then(users.findById(userId))
                .switchIfEmpty(Mono.error(new AccountStandingException(AccountStandingException.Kind.NOT_FOUND, "Unknown person")))
                .zipWith(users.history(userId, 100).collectList())
                .map(t -> new PersonFile(view(t.getT1()), t.getT2()));
    }

    private com.yowyob.tiibntick.common.audit.IAdminActionRecorder journal;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setJournal(com.yowyob.tiibntick.common.audit.IAdminActionRecorder journal) {
        this.journal = journal;
    }

    /** A line in the administration journal for a read of personal data; never blocks or fails the read. */
    private Mono<Void> traceRead(TntUserIdentity admin, String action, String objectType, String objectId) {
        if (journal == null || admin == null) {
            return Mono.empty();
        }
        return journal.record(new com.yowyob.tiibntick.common.audit.IAdminActionRecorder.AdminAction(
                        admin.userId(), action, objectType, objectId, admin.tenantId(), null, null))
                .onErrorResume(e -> Mono.empty());
    }

    @PostMapping("/{userId}/sanction")
    @RequirePermission(resource = "user", action = "sanction")
    @Operation(summary = "Restrict, suspend (with an end date) or ban a person; the reason is mandatory")
    public Mono<PersonView> sanction(@PathVariable UUID userId, @Valid @RequestBody SanctionRequest body,
                                     @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        AccountStatus to;
        try {
            to = AccountStatus.valueOf(body.status() == null ? "" : body.status().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return Mono.error(new AccountStandingException(AccountStandingException.Kind.INVALID,
                    "status must be RESTRICTED, SUSPENDED or BANNED"));
        }
        return standing.sanction(userId, to, body.reason(), body.until(), Boolean.TRUE.equals(body.immediate()), admin.userId())
                .map(this::view);
    }

    @PostMapping("/{userId}/lift")
    @RequirePermission(resource = "user", action = "sanction")
    @Operation(summary = "Reinstate a sanctioned person; the reason is mandatory")
    public Mono<PersonView> lift(@PathVariable UUID userId, @Valid @RequestBody LiftRequest body,
                                 @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return standing.lift(userId, body.reason(), admin.userId()).map(this::view);
    }

    @PostMapping("/{userId}/identity")
    @RequirePermission(resource = "user-kyc", action = "validate")
    @Operation(summary = "Decide a person's identity verification: VERIFIED, REJECTED (reason mandatory) or PENDING (withdraws it)")
    public Mono<PersonView> decideIdentity(@PathVariable UUID userId, @Valid @RequestBody IdentityDecisionRequest body,
                                           @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return identity.decide(userId, body.decision(), body.reason(), admin.userId()).map(this::view);
    }

    @GetMapping("/support-messages")
    @RequirePermission(resource = "user", action = "read")
    @Operation(summary = "Messages written to the support (open ones by default)")
    public Flux<SupportMessageView> supportMessages(@RequestParam(defaultValue = "true") boolean onlyOpen,
                                                    @RequestParam(defaultValue = "50") int limit,
                                                    @RequestParam(defaultValue = "0") int offset,
                                                    @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return traceRead(admin, "READ_SUPPORT_MESSAGES", "SUPPORT", onlyOpen ? "open" : "all")
                .thenMany(support.list(onlyOpen, limit, offset).map(UserAdminController::view));
    }

    @PostMapping("/support-messages/{messageId}/handled")
    @RequirePermission(resource = "user", action = "sanction")
    @Operation(summary = "Mark a support message as handled")
    public Mono<SupportMessageView> handled(@PathVariable UUID messageId,
                                            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return support.markHandled(messageId, admin.userId()).map(UserAdminController::view);
    }

    private PersonView view(TntUser u) {
        AccountStatus status = u.effectiveStatus(clock.instant());
        return new PersonView(u.userId(), status.name(), u.statusReason(), u.statusSince(), u.statusUntil(),
                u.statusDecidedBy(), u.identityKycStatus(), u.identityVerified(), u.identityVerifiedAt(),
                u.identityRejection(), u.termsVersion(), u.firstSeenAt(), u.firstSeenPlatform(), u.lastSeenAt(),
                u.kernelActorId() != null, u.version());
    }

    private static SupportMessageView view(SupportMessage m) {
        return new SupportMessageView(m.id(), m.userId(), m.body(), m.createdAt(), m.handledAt(), m.handledBy());
    }
}
