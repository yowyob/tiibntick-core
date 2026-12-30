package com.yowyob.tiibntick.core.actor.application.service;

import com.yowyob.tiibntick.core.actor.application.command.SubmitKycCommand;
import com.yowyob.tiibntick.core.actor.application.command.ValidateKycCommand;
import com.yowyob.tiibntick.core.actor.application.port.in.ISubmitKycUseCase;
import com.yowyob.tiibntick.core.actor.application.port.in.IValidateKycUseCase;
import com.yowyob.tiibntick.core.actor.application.port.out.ActorDidAnchorPayload;
import com.yowyob.tiibntick.core.actor.application.port.out.IActorDidAnchorPort;
import com.yowyob.tiibntick.core.actor.application.port.out.IActorEventPublisher;
import com.yowyob.tiibntick.core.actor.application.port.out.IDelivererRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.IFreelancerRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.IKycSubmissionRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.IRelayOperatorRepository;
import com.yowyob.tiibntick.core.actor.domain.event.ActorProfileUpdatedEvent;
import com.yowyob.tiibntick.core.actor.domain.event.KycValidatedEvent;
import com.yowyob.tiibntick.core.actor.domain.exception.KycAlreadyVerifiedException;
import com.yowyob.tiibntick.core.actor.domain.model.KycStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class ActorKycService implements ISubmitKycUseCase, IValidateKycUseCase {

    private final IDelivererRepository delivererRepository;
    private final IFreelancerRepository freelancerRepository;
    private final IRelayOperatorRepository relayOperatorRepository;
    private final IActorEventPublisher eventPublisher;
    private final IActorDidAnchorPort actorDidAnchorPort;
    private final PersonIdentityService personIdentity;
    private final IKycSubmissionRepository submissions;

    public ActorKycService(IDelivererRepository delivererRepository,
                      IFreelancerRepository freelancerRepository,
                      IRelayOperatorRepository relayOperatorRepository,
                      IActorEventPublisher eventPublisher,
                      IActorDidAnchorPort actorDidAnchorPort,
                      PersonIdentityService personIdentity,
                      IKycSubmissionRepository submissions) {
        this.delivererRepository = delivererRepository;
        this.freelancerRepository = freelancerRepository;
        this.relayOperatorRepository = relayOperatorRepository;
        this.eventPublisher = eventPublisher;
        this.actorDidAnchorPort = actorDidAnchorPort;
        this.personIdentity = personIdentity;
        this.submissions = submissions;
    }

    @Override
    public Mono<Void> submitKyc(SubmitKycCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        Mono<Void> saveMono = switch (command.actorType()) {
            case PERMANENT_DELIVERER -> delivererRepository
                    .findByActorId(command.tenantId(), command.actorId())
                    .flatMap(p -> {
                        if (p.isKycVerified()) {
                            return Mono.error(new KycAlreadyVerifiedException(p.actorId()));
                        }
                        return delivererRepository.save(p.withKycStatus(KycStatus.UNDER_REVIEW));
                    })
                    .then();
            case FREELANCER -> freelancerRepository
                    .findByActorId(command.tenantId(), command.actorId())
                    .flatMap(p -> {
                        if (p.isKycVerified()) {
                            return Mono.error(new KycAlreadyVerifiedException(p.actorId()));
                        }
                        return freelancerRepository.save(p.withKycStatus(KycStatus.UNDER_REVIEW));
                    })
                    .then();
            case RELAY_OPERATOR -> relayOperatorRepository
                    .findByActorId(command.tenantId(), command.actorId())
                    .flatMap(p -> {
                        if (p.isKycVerified()) {
                            return Mono.error(new KycAlreadyVerifiedException(p.actorId()));
                        }
                        return relayOperatorRepository.save(p.withKycStatus(KycStatus.UNDER_REVIEW));
                    })
                    .then();
            default -> Mono.error(new IllegalArgumentException(
                    "KYC not applicable for actor type: " + command.actorType()));
        };
        // the file the reviewer will examine is kept (IDF-008), not only the status change
        Mono<Void> keepFile = Mono.defer(() -> submissions.record(command.tenantId(), command.actorId(),
                command.actorType().name(), command.documentType(), command.documentUrl()));
        return saveMono.then(keepFile).then(personIdentity.onSubmitted(command.actorId()))
                .then(eventPublisher.publishProfileUpdated(ActorProfileUpdatedEvent.of(
                command.actorId(), command.tenantId(), command.actorType().name(), "KYC_SUBMITTED")));
    }

    @Override
    @Transactional
    public Mono<Void> validateKyc(ValidateKycCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        if (command.validatedBy() != null && command.validatedBy().equals(command.actorId().toString())) {
            return Mono.error(new IllegalStateException("A reviewer cannot decide their own KYC file"));
        }
        KycValidatedEvent event = KycValidatedEvent.of(command.actorId(), command.tenantId(),
                command.actorType().name(), command.newKycStatus().name(), command.validatedBy());

        Mono<Void> saveMono = switch (command.actorType()) {
            case PERMANENT_DELIVERER -> delivererRepository
                    .findByActorId(command.tenantId(), command.actorId())
                    .flatMap(p -> checkTransition(p.kycStatus(), command.newKycStatus())
                            .then(Mono.defer(() -> delivererRepository.save(p.withKycStatus(command.newKycStatus())))))
                    .flatMap(saved -> anchorDidIfNeeded(command, saved.blockchainDid())
                            .flatMap(did -> delivererRepository.save(saved.withBlockchainDid(did)))
                            .defaultIfEmpty(saved))
                    .then();
            case FREELANCER -> freelancerRepository
                    .findByActorId(command.tenantId(), command.actorId())
                    .flatMap(p -> checkTransition(p.kycStatus(), command.newKycStatus())
                            .then(Mono.defer(() -> freelancerRepository.save(p.withKycStatus(command.newKycStatus())))))
                    .flatMap(saved -> anchorDidIfNeeded(command, saved.blockchainDid())
                            .flatMap(did -> freelancerRepository.save(saved.withBlockchainDid(did)))
                            .defaultIfEmpty(saved))
                    .then();
            case RELAY_OPERATOR -> relayOperatorRepository
                    .findByActorId(command.tenantId(), command.actorId())
                    .flatMap(p -> checkTransition(p.kycStatus(), command.newKycStatus())
                            .then(Mono.defer(() -> relayOperatorRepository.save(p.withKycStatus(command.newKycStatus())))))
                    .flatMap(saved -> anchorDidIfNeeded(command, saved.blockchainDid())
                            .flatMap(did -> relayOperatorRepository.save(saved.withBlockchainDid(did)))
                            .defaultIfEmpty(saved))
                    .then();
            default -> Mono.error(new IllegalArgumentException(
                    "KYC validation not applicable for actor type: " + command.actorType()));
        };

        return saveMono
                .then(Mono.defer(() -> submissions.markDecided(command.tenantId(), command.actorId(),
                        command.newKycStatus().name(), parseUuid(command.validatedBy()), command.rejectionReason())))
                .then(personIdentity.onProfileDecided(command.actorId(), command.newKycStatus().name(),
                        parseUuid(command.validatedBy()), command.rejectionReason()))
                .then(eventPublisher.publishKycValidated(event))
                .then(eventPublisher.publishProfileUpdated(ActorProfileUpdatedEvent.of(
                        command.actorId(), command.tenantId(), command.actorType().name(),
                        "KYC_VALIDATED")));
    }

    /**
     * Anchors the actor's blockchain DID on {@code tnt-trust-core}, best-effort, but
     * only once — when KYC just transitioned to VERIFIED and no DID exists yet.
     * A trust-anchoring failure must never fail KYC validation.
     */
    private Mono<String> anchorDidIfNeeded(ValidateKycCommand command, String existingDid) {
        if (command.newKycStatus() != KycStatus.VERIFIED || existingDid != null) {
            return Mono.empty();
        }
        ActorDidAnchorPayload payload = new ActorDidAnchorPayload(command.tenantId(), command.actorId());
        return actorDidAnchorPort.issueDid(payload)
                .onErrorResume(e -> {
                    log.warn("Failed to anchor DID on-chain — actorId={}: {}",
                            command.actorId(), e.getMessage());
                    return Mono.empty();
                });
    }

    /**
     * The decisions a reviewer may take (IDF-008): a file under review is verified or rejected; a flagged actor is
     * cleared (VERIFIED) or confirmed (REJECTED); a verified actor can be rejected or flagged again; a profile that
     * submitted nothing (PENDING) cannot be verified. A decision must be a real one.
     */
    static Mono<Void> checkTransition(KycStatus current, KycStatus target) {
        boolean ok = switch (current == null ? KycStatus.PENDING : current) {
            case UNDER_REVIEW -> target == KycStatus.VERIFIED || target == KycStatus.REJECTED
                    || target == KycStatus.FLAGGED;
            case FLAGGED -> target == KycStatus.VERIFIED || target == KycStatus.REJECTED;
            case VERIFIED -> target == KycStatus.REJECTED || target == KycStatus.FLAGGED;
            case REJECTED -> target == KycStatus.FLAGGED;
            case PENDING -> target == KycStatus.FLAGGED;
        };
        return ok ? Mono.empty() : Mono.error(new IllegalStateException(
                "KYC status cannot go from " + current + " to " + target));
    }

    private static java.util.UUID parseUuid(String value) {
        try {
            return value == null ? null : java.util.UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
