package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.IEscrowUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IKernelPaymentGatewayPort;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IPaymentMirrorRepository;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.EscrowMirror;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.PaymentIntent;
import com.yowyob.tiibntick.core.billing.wallet.domain.policy.EscrowOutcomePolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * What a platform administrator does on the money of deliveries (spec 7.4 L5, L6): look at the escrows of every
 * tenant, settle a stuck one by hand (pay the courier or give the payer the money back), and check that the platform
 * wallet is configured. Every action is written to the immutable journal. The money itself moves through the same
 * {@link IEscrowUseCase#apply} as the automatic outcomes, so the Kernel and the mirrors stay consistent.
 */
@Service
public class EscrowAdminService {

    private static final Logger log = LoggerFactory.getLogger(EscrowAdminService.class);
    static final int MAX_PAGE_SIZE = 100;
    /** A manual move of money is explained in a sentence, not a word (audit BIL-016). */
    static final int MIN_REASON_LENGTH = 10;

    private final IEscrowUseCase escrow;
    private final IPaymentMirrorRepository mirrors;
    private final ObjectProvider<IKernelPaymentGatewayPort> gateway;
    private final String platformWalletId;
    private IAdminActionRecorder journal;

    public EscrowAdminService(IEscrowUseCase escrow, IPaymentMirrorRepository mirrors,
                              ObjectProvider<IKernelPaymentGatewayPort> gateway,
                              @Value("${tnt.payments.platform-wallet-id:}") String platformWalletId) {
        this.escrow = escrow;
        this.mirrors = mirrors;
        this.gateway = gateway;
        this.platformWalletId = platformWalletId == null ? "" : platformWalletId.trim();
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setJournal(IAdminActionRecorder journal) {
        this.journal = journal;
    }

    public Mono<List<Map<String, Object>>> list(String status, int page, int size) {
        return Mono.defer(() -> {
            EscrowMirror.Status wanted = status == null || status.isBlank() ? null : parse(status);
            int n = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
            return mirrors.listEscrows(wanted, n, (long) Math.max(0, page) * n).map(EscrowAdminService::row)
                    .collectList();
        });
    }

    /** Writes again the settlements the Kernel release left unrecorded (BIL-006); the action is journaled. */
    public Mono<Map<String, Object>> reconcileSettlements(UUID admin) {
        return escrow.reconcileSettlements(100, 10).flatMap(count -> {
            Mono<Void> trace = journal == null ? Mono.empty()
                    : journal.record(new IAdminActionRecorder.AdminAction(admin, "SETTLEMENT_RECONCILE", "SETTLEMENT",
                            "all", null, "reconciliation of released escrows without settlement",
                            Map.of("recorded", String.valueOf(count))));
            return trace.thenReturn(Map.<String, Object>of("recorded", count));
        });
    }

    public Mono<Map<String, Object>> get(UUID deliveryId) {
        return mirrors.findEscrow(deliveryId, EscrowMirror.DELIVERY)
                .switchIfEmpty(Mono.error(notFound(deliveryId)))
                .flatMap(m -> mirrors.findIntentByDelivery(deliveryId).map(java.util.Optional::of)
                        .defaultIfEmpty(java.util.Optional.empty())
                        .map(intent -> {
                            Map<String, Object> row = row(m);
                            intent.ifPresent(i -> {
                                row.put("payerActorId", i.payerActorId());
                                row.put("courierActorId", i.courierActorId());
                                row.put("mode", i.mode());
                            });
                            return row;
                        }));
    }

    /** Pays the courier ({@code release}) or gives the payer the money back ({@code refund}). */
    public Mono<Map<String, Object>> settle(UUID deliveryId, EscrowOutcomePolicy.Action action, UUID adminUserId,
                                            String reason) {
        if (action != EscrowOutcomePolicy.Action.RELEASE && action != EscrowOutcomePolicy.Action.REFUND) {
            return Mono.error(new IllegalArgumentException("Only release or refund can be settled by hand"));
        }
        if (reason == null || reason.isBlank()) {
            return Mono.error(new WalletSettlementException("ADMIN_REASON_REQUIRED", 400,
                    "A reason is mandatory to settle an escrow by hand"));
        }
        if (reason.trim().length() < MIN_REASON_LENGTH) {
            return Mono.error(new WalletSettlementException("ADMIN_REASON_TOO_SHORT", 400,
                    "The reason must hold at least " + MIN_REASON_LENGTH + " characters"));
        }
        if (journal == null) {
            // no money moves without its trace: the action is refused when the immutable journal is not wired
            log.error("ADMIN_JOURNAL_UNAVAILABLE a manual escrow settlement was refused, no journal is wired");
            return Mono.error(new WalletSettlementException("ADMIN_JOURNAL_UNAVAILABLE", 503,
                    "The administration journal is not available: the manual settlement is refused"));
        }
        return mirrors.findEscrow(deliveryId, EscrowMirror.DELIVERY)
                .switchIfEmpty(Mono.error(notFound(deliveryId)))
                .flatMap(m -> {
                    if (m.status().isFinal()) {
                        return Mono.error(new WalletSettlementException("ESCROW_ALREADY_SETTLED", 409,
                                "The escrow of delivery " + deliveryId + " is already " + m.status()));
                    }
                    String why = "ADMIN: " + reason.trim();
                    // a frozen escrow is thawed first: the Kernel settles a held escrow
                    Mono<EscrowMirror> ready = m.status() == EscrowMirror.Status.FROZEN
                            ? escrow.apply(deliveryId, EscrowOutcomePolicy.Action.UNFREEZE, why)
                            : Mono.just(m);
                    return ready.then(Mono.defer(() -> escrow.apply(deliveryId, action, why)))
                            .flatMap(done -> record(adminUserId, action, deliveryId, m, reason).thenReturn(done));
                })
                .map(EscrowAdminService::row);
    }

    private com.yowyob.tiibntick.core.billing.wallet.application.port.out.PlatformWalletStore chosen;
    private com.yowyob.tiibntick.core.billing.wallet.application.port.out.IKernelSettlementPort kernelPort;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setChosenWalletSupport(
            com.yowyob.tiibntick.core.billing.wallet.application.port.out.PlatformWalletStore chosen,
            com.yowyob.tiibntick.core.billing.wallet.application.port.out.IKernelSettlementPort kernelPort) {
        this.chosen = chosen;
        this.kernelPort = kernelPort;
    }

    /**
     * Which wallet receives the platform share, and what does the Kernel say about it? {@code source} is
     * {@code CONFIGURED} (the environment), {@code CHOSEN} (an administrator chose it, D-421) or {@code NONE}.
     * Never exposes a secret.
     */
    public Mono<Map<String, Object>> platformWallet() {
        Map<String, Object> out = new LinkedHashMap<>();
        if (!platformWalletId.isBlank()) {
            out.put("source", "CONFIGURED");
            return describe(platformWalletId, out);
        }
        return (chosen == null ? Mono.<UUID>empty() : chosen.find())
                .flatMap(id -> {
                    out.put("source", "CHOSEN");
                    return describe(id.toString(), out);
                })
                .switchIfEmpty(Mono.defer(() -> {
                    out.put("source", "NONE");
                    out.put("configured", false);
                    out.put("hint", "No platform wallet: an administrator signs in with the account that must receive the"
                            + " platform share and calls POST /api/v1/admin/payments/platform-wallet (or sets"
                            + " TNT_PAYMENTS_PLATFORM_WALLET_ID); until then every delivery payment answers 503"
                            + " PLATFORM_WALLET_MISSING.");
                    return Mono.just(out);
                }));
    }

    /**
     * D-421 — the administrator's OWN Kernel wallet becomes the platform wallet (their own bearer: no service account). Found
     * when they already have one, created otherwise; the choice is journaled. Refused when an id is configured in the
     * environment, which always wins.
     */
    public Mono<Map<String, Object>> adoptPlatformWallet(UUID adminUserId) {
        if (!platformWalletId.isBlank()) {
            return Mono.error(new WalletSettlementException("PLATFORM_WALLET_CONFIGURED", 409,
                    "The platform wallet is set by TNT_PAYMENTS_PLATFORM_WALLET_ID: remove it to choose another"));
        }
        if (chosen == null || kernelPort == null) {
            return Mono.error(new WalletSettlementException("PLATFORM_WALLET_UNAVAILABLE", 503,
                    "Choosing the platform wallet is not available on this deployment"));
        }
        return kernelPort.myWallet()
                .switchIfEmpty(Mono.defer(() -> kernelPort.createMyWallet("TiiBnTick — plateforme")))
                .flatMap(w -> chosen.save(w.id(), adminUserId).thenReturn(w.id()))
                .flatMap(id -> {
                    Mono<Void> trace = journal == null ? Mono.empty()
                            : journal.record(new IAdminActionRecorder.AdminAction(adminUserId, "PLATFORM_WALLET_CHOSEN",
                                    "PLATFORM_WALLET", id.toString(), null, "platform wallet chosen by an administrator",
                                    Map.of("walletId", id.toString())));
                    return trace.then(platformWallet());
                });
    }

    private Mono<Map<String, Object>> describe(String walletId, Map<String, Object> out) {
        out.put("configured", true);
        out.put("walletId", walletId);
        UUID id;
        try {
            id = UUID.fromString(walletId);
        } catch (IllegalArgumentException e) {
            out.put("valid", false);
            out.put("hint", "The platform wallet id is not a UUID.");
            return Mono.just(out);
        }
        out.put("valid", true);
        IKernelPaymentGatewayPort kernel = gateway.getIfAvailable();
        if (kernel == null) {
            return Mono.just(out);
        }
        return kernel.getWallet(id)
                .map(w -> {
                    out.put("found", true);
                    out.put("balance", w.balance());
                    out.put("ownerType", w.ownerType());
                    return out;
                })
                .defaultIfEmpty(out)
                .onErrorResume(e -> {
                    out.put("found", false);
                    out.put("kernelError", e.getClass().getSimpleName());
                    return Mono.just(out);
                });
    }

    private Mono<Void> record(UUID admin, EscrowOutcomePolicy.Action action, UUID deliveryId, EscrowMirror before,
                              String reason) {
        if (journal == null) {
            return Mono.empty();
        }
        return journal.record(new IAdminActionRecorder.AdminAction(admin,
                action == EscrowOutcomePolicy.Action.RELEASE ? "ESCROW_RELEASE" : "ESCROW_REFUND", "ESCROW",
                deliveryId.toString(), before.tenantId(), reason,
                Map.of("previousStatus", before.status().name(), "amount", String.valueOf(before.amount()),
                        "currency", String.valueOf(before.currency()))));
    }

    static Map<String, Object> row(EscrowMirror m) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", m.id());
        r.put("tenantId", m.tenantId());
        r.put("deliveryId", m.deliveryId());
        r.put("kernelEscrowId", m.kernelEscrowId());
        r.put("status", m.status().name());
        r.put("amount", m.amount());
        r.put("currency", m.currency());
        r.put("reason", m.reason());
        r.put("createdAt", m.createdAt());
        r.put("updatedAt", m.updatedAt());
        return r;
    }

    private static EscrowMirror.Status parse(String s) {
        try {
            return EscrowMirror.Status.valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new WalletSettlementException("ESCROW_STATUS_INVALID", 400, "Unknown escrow status " + s);
        }
    }

    private static WalletSettlementException notFound(UUID deliveryId) {
        return new WalletSettlementException("ESCROW_NOT_FOUND", 404, "No escrow for delivery " + deliveryId);
    }
}
