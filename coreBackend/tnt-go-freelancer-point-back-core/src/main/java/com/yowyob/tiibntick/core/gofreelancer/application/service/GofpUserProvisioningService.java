package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.user.UserStatus;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.IKernelUserAccountPort;
import com.yowyob.tiibntick.core.actor.domain.model.KernelUserAccount;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Provisions the {@code gofp_users} row of a signed-in person on their first authenticated call.
 *
 * <p>The row uses {@code coreUserId = JWT sub} by construction, ensuring that GPS-write and presence-read paths
 * converge on the same identity key without requiring an explicit registration.
 *
 * <p>Who the person is comes from the Kernel (D-401): every Kernel account has a username, a name, an account address
 * (often a {@code @yowyob} login alias that cannot receive mail yet) and a recovery address, the mailbox the person
 * really reads. The row takes the mailbox ({@link KernelUserAccount#mailbox()}), the names and the phone from
 * {@code GET /api/users/me}, read with the caller's own token. Only when the Kernel gives nothing, or refuses, does the
 * row fall back to the technical placeholder {@code user+<id>@gofp.provisioned} that satisfies the
 * {@code email NOT NULL UNIQUE} column. A row created before this rule, or while the Kernel was unreachable, is
 * completed on a later call (a name that is blank, an address that is still the placeholder); a real value already in
 * the row is never overwritten.
 *
 * @author François-Charles ATANGA
 */
@Slf4j
@Service
public class GofpUserProvisioningService {

    static final String PLACEHOLDER_SUFFIX = "@gofp.provisioned";
    private static final Duration KERNEL_READ_TIMEOUT = Duration.ofSeconds(5);

    private final GofpUserRepository userRepository;
    private final IKernelUserAccountPort kernel;

    @Autowired
    public GofpUserProvisioningService(GofpUserRepository userRepository, IKernelUserAccountPort kernel) {
        this.userRepository = userRepository;
        this.kernel = kernel;
    }

    /** Without a Kernel link (tests): the row stays what the placeholder says. */
    public GofpUserProvisioningService(GofpUserRepository userRepository) {
        this(userRepository, null);
    }

    /** The technical address of an account provisioned without a known mailbox. */
    public static String placeholderEmail(UUID coreUserId) {
        return "user+" + coreUserId + PLACEHOLDER_SUFFIX;
    }

    public static boolean isPlaceholder(String email) {
        return email == null || email.isBlank() || email.trim().toLowerCase(java.util.Locale.ROOT).endsWith(PLACEHOLDER_SUFFIX);
    }

    /**
     * Returns the {@code GofpUser} of {@code coreUserId}, creating it when absent and completing it from the Kernel
     * when it still holds placeholders. Idempotent; never fails because of the Kernel.
     */
    public Mono<GofpUser> provisionIfAbsent(UUID coreUserId) {
        return userRepository.findByCoreUserId(coreUserId)
                .flatMap(this::completeFromKernel)
                .switchIfEmpty(Mono.defer(() -> create(coreUserId)));
    }

    private Mono<GofpUser> create(UUID coreUserId) {
        return kernelAccount()
                .map(java.util.Optional::of)
                .defaultIfEmpty(java.util.Optional.empty())
                .flatMap(account -> {
                    GofpUser user = newRow(coreUserId);
                    account.ifPresent(a -> apply(user, a));
                    log.info("Auto-provisioning GofpUser for coreUserId={} (kernel profile: {})", coreUserId, account.isPresent());
                    return userRepository.save(user)
                            // The mailbox is already used by another row (UNIQUE): keep the placeholder rather than fail.
                            .onErrorResume(e -> account.isPresent() && !isPlaceholder(user.getEmail())
                                    ? Mono.defer(() -> {
                                        log.warn("GofpUser {}: kernel address already used, keeping the placeholder: {}", coreUserId, e.getMessage());
                                        GofpUser plain = newRow(coreUserId);
                                        account.ifPresent(a -> applyNames(plain, a));
                                        return userRepository.save(plain);
                                    })
                                    : Mono.error(e));
                });
    }

    private GofpUser newRow(UUID coreUserId) {
        return GofpUser.builder()
                .id(coreUserId) // one identity: the row id is the actor id (lot L3, C1)
                .coreUserId(coreUserId)
                .firstName("")
                .lastName("")
                .email(placeholderEmail(coreUserId))
                .status(UserStatus.ACTIVE)
                .isActive(true)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    private Mono<GofpUser> completeFromKernel(GofpUser user) {
        boolean namesMissing = blank(user.getFirstName()) && blank(user.getLastName());
        if (!namesMissing && !isPlaceholder(user.getEmail())) {
            return Mono.just(user);
        }
        return kernelAccount()
                .flatMap(account -> {
                    boolean changed = false;
                    if (namesMissing) {
                        changed |= applyNames(user, account);
                    }
                    if (isPlaceholder(user.getEmail()) && account.mailbox() != null) {
                        user.setEmail(account.mailbox());
                        changed = true;
                    }
                    if (blank(user.getPhone()) && !blank(account.phoneNumber())) {
                        user.setPhone(account.phoneNumber().trim());
                        changed = true;
                    }
                    if (!changed) {
                        return Mono.just(user);
                    }
                    user.setUpdatedAt(Instant.now());
                    user.markNotNew();
                    return userRepository.save(user)
                            .onErrorResume(e -> {
                                log.warn("GofpUser {}: completing from the kernel failed: {}", user.getCoreUserId(), e.getMessage());
                                return Mono.just(user);
                            });
                })
                .defaultIfEmpty(user);
    }

    /** The caller's Kernel account; empty (never an error) when there is no link, no token or the Kernel does not answer. */
    private Mono<KernelUserAccount> kernelAccount() {
        if (kernel == null) {
            return Mono.empty();
        }
        return kernel.findCurrent()
                .timeout(KERNEL_READ_TIMEOUT)
                .onErrorResume(e -> {
                    log.debug("Kernel account not readable while provisioning: {}", e.getMessage());
                    return Mono.empty();
                });
    }

    private static void apply(GofpUser user, KernelUserAccount account) {
        applyNames(user, account);
        if (account.mailbox() != null) {
            user.setEmail(account.mailbox());
        }
        if (!blank(account.phoneNumber())) {
            user.setPhone(account.phoneNumber().trim());
        }
    }

    /** First and last name from the Kernel; failing that, the username as first name (the name Go also shows). */
    private static boolean applyNames(GofpUser user, KernelUserAccount account) {
        String first = account.firstName() == null ? "" : account.firstName().trim();
        String last = account.lastName() == null ? "" : account.lastName().trim();
        if (first.isEmpty() && last.isEmpty() && !blank(account.username())) {
            first = account.username().trim();
        }
        if (first.isEmpty() && last.isEmpty()) {
            return false;
        }
        user.setFirstName(first);
        user.setLastName(last);
        return true;
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
