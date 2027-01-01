package com.yowyob.tiibntick.core.billing.wallet.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.billing.wallet.application.service.EscrowAdminService;
import com.yowyob.tiibntick.core.billing.wallet.application.service.WalletExceptionService;
import com.yowyob.tiibntick.core.billing.wallet.domain.policy.EscrowOutcomePolicy;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Platform administration of the money of deliveries (TNT_ADMIN): escrows of every tenant and the platform wallet. */
@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Payment administration", description = "TNT_ADMIN: escrows of every tenant, manual settlement, platform wallet")
public class EscrowAdminController {

    private final EscrowAdminService admin;
    private final WalletExceptionService exceptions;

    public EscrowAdminController(EscrowAdminService admin, WalletExceptionService exceptions) {
        this.admin = admin;
        this.exceptions = exceptions;
    }

    @Operation(summary = "Money cases left to the administrator (TNT_ADMIN)",
            description = "Unrecorded payments, undecided outcomes, failed fund payments... newest first, 100 per page "
                    + "at most. Filter by status OPEN or RESOLVED.")
    @GetMapping("/wallet-exceptions")
    @RequirePermission(resource = "escrow-admin", action = "read")
    public Mono<List<Map<String, Object>>> walletExceptions(@RequestParam(required = false) String status,
                                                            @RequestParam(defaultValue = "0") int page,
                                                            @RequestParam(defaultValue = "20") int size) {
        return exceptions.list(status, page, size);
    }

    @Operation(summary = "Close a money case once settled by hand (TNT_ADMIN)",
            description = "The note is mandatory and journaled. 404 when the case does not exist or is already resolved.")
    @PostMapping("/wallet-exceptions/{id}/resolve")
    @RequirePermission(resource = "escrow-admin", action = "manage")
    public Mono<Map<String, Object>> resolveWalletException(
            @PathVariable UUID id, @Parameter(hidden = true) @CurrentUser TntUserIdentity adminUser,
            @RequestParam String note) {
        return exceptions.resolve(id, adminUser.userId(), note)
                .switchIfEmpty(Mono.error(new org.springframework.web.server.ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No open case " + id)));
    }

    @Operation(summary = "Escrows of every tenant (TNT_ADMIN)", description = "Newest first, 100 per page at most.")
    @GetMapping("/escrows")
    @RequirePermission(resource = "escrow-admin", action = "read")
    public Mono<List<Map<String, Object>>> list(@RequestParam(required = false) String status,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return admin.list(status, page, size);
    }

    @Operation(summary = "The escrow of a delivery, with its payer and courier (TNT_ADMIN)")
    @GetMapping("/escrows/{deliveryId}")
    @RequirePermission(resource = "escrow-admin", action = "read")
    public Mono<Map<String, Object>> get(@PathVariable UUID deliveryId) {
        return admin.get(deliveryId);
    }

    @Operation(summary = "Pay the courier of a stuck escrow by hand (TNT_ADMIN)",
            description = "409 when the escrow is already released or refunded. The reason is mandatory and journaled.")
    @PostMapping("/escrows/{deliveryId}/release")
    @RequirePermission(resource = "escrow-admin", action = "manage")
    public Mono<Map<String, Object>> release(@PathVariable UUID deliveryId,
                                             @Parameter(hidden = true) @CurrentUser TntUserIdentity adminUser,
                                             @RequestParam String reason) {
        return admin.settle(deliveryId, EscrowOutcomePolicy.Action.RELEASE, adminUser.userId(), reason);
    }

    @Operation(summary = "Give the payer the money of a stuck escrow back (TNT_ADMIN)",
            description = "409 when the escrow is already released or refunded. The reason is mandatory and journaled.")
    @PostMapping("/escrows/{deliveryId}/refund")
    @RequirePermission(resource = "escrow-admin", action = "manage")
    public Mono<Map<String, Object>> refund(@PathVariable UUID deliveryId,
                                            @Parameter(hidden = true) @CurrentUser TntUserIdentity adminUser,
                                            @RequestParam String reason) {
        return admin.settle(deliveryId, EscrowOutcomePolicy.Action.REFUND, adminUser.userId(), reason);
    }

    @Operation(summary = "Record again the settlements the Kernel release left unrecorded (TNT_ADMIN)",
            description = "Looks at the latest released escrows; returns how many settlements it wrote. Journaled.")
    @PostMapping("/escrows/reconcile-settlements")
    @RequirePermission(resource = "escrow-admin", action = "manage")
    public Mono<Map<String, Object>> reconcileSettlements(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity adminUser) {
        return admin.reconcileSettlements(adminUser.userId());
    }

    /** A refused settlement answers with its own status (404 unknown, 409 already settled, 400 bad input). */
    @ExceptionHandler(WalletSettlementException.class)
    public Mono<ProblemDetail> onSettlement(WalletSettlementException ex) {
        HttpStatus status = HttpStatus.resolve(ex.getHttpStatus());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status != null ? status : HttpStatus.CONFLICT,
                ex.getMessage());
        pd.setType(URI.create("urn:tiibntick:payment:" + ex.getCode().toLowerCase()));
        pd.setTitle("Escrow administration refused");
        pd.setProperty("code", ex.getCode());
        return Mono.just(pd);
    }

    @Operation(summary = "Is the platform wallet configured? (TNT_ADMIN)",
            description = "Answers whether TNT_PAYMENTS_PLATFORM_WALLET_ID is set and what the Kernel says about "
                    + "that wallet. Never exposes a secret.")
    @GetMapping("/payments/platform-wallet")
    @RequirePermission(resource = "escrow-admin", action = "read")
    public Mono<Map<String, Object>> platformWallet() {
        return admin.platformWallet();
    }

    @Operation(summary = "Choose the platform wallet: the caller's own Kernel wallet (TNT_ADMIN)",
            description = "D-421. The administrator signs in with the account that must receive the platform share: their own"
                    + " Kernel wallet (created if they have none) becomes the platform wallet. Uses the caller's own token,"
                    + " never a service account. 409 when the environment already sets TNT_PAYMENTS_PLATFORM_WALLET_ID.")
    @PostMapping("/payments/platform-wallet")
    @RequirePermission(resource = "escrow-admin", action = "manage")
    public Mono<Map<String, Object>> choosePlatformWallet(
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return admin.adoptPlatformWallet(ctx == null ? null : ctx.userId());
    }
}
