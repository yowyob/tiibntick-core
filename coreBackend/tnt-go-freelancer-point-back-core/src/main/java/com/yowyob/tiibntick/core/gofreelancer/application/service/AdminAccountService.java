package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpClientRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpClient;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.client.ClientStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.deliveryNeed.DeliveryNeedStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.freelancer.FreelancerStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.user.UserStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Account lifecycle actions of the platform administrators on the Go-Freelancer market (spec 7.4 L3):
 * the <em>logical deletion</em> of a courier or a client profile, and the real status changes of a client.
 *
 * <p>Nothing is ever hard-deleted: the deliveries, payments and ratings of the person keep pointing at a row. A
 * deleted profile is {@code REVOKED}, inactive, and its personal data (name, e-mail, phone, ID numbers, photo) in the
 * Go mirror is replaced by neutral values. The deletion is refused (409) while the person still has an unfinished
 * delivery or an open delivery need, and it needs a reason. Every action is written to the immutable journal.
 */
@Service
public class AdminAccountService {

    private static final Set<DeliveryNeedStatus> OPEN_NEEDS = Set.of(DeliveryNeedStatus.PENDING,
            DeliveryNeedStatus.ACCEPTED, DeliveryNeedStatus.ASSIGNED, DeliveryNeedStatus.IN_PROGRESS);

    private final GofpFreelancerRepository freelancers;
    private final GofpClientRepository clients;
    private final GofpUserRepository users;
    private final DeliveryRepository deliveries;
    private final IDeliveryNeedRepository needs;
    private IAdminActionRecorder journal;

    public AdminAccountService(GofpFreelancerRepository freelancers, GofpClientRepository clients,
                               GofpUserRepository users, DeliveryRepository deliveries,
                               IDeliveryNeedRepository needs) {
        this.freelancers = freelancers;
        this.clients = clients;
        this.users = users;
        this.deliveries = deliveries;
        this.needs = needs;
    }

    @Autowired(required = false)
    public void setJournal(IAdminActionRecorder journal) {
        this.journal = journal;
    }

    public Mono<Map<String, Object>> deleteFreelancer(UUID id, UUID adminUserId, String reason) {
        return requireReason(reason).then(Mono.defer(() -> freelancers.findById(id)
                .switchIfEmpty(notFound("freelancer", id))
                .flatMap(f -> {
                    List<UUID> ids = new ArrayList<>();
                    if (f.getCoreFreelancerId() != null) ids.add(f.getCoreFreelancerId());
                    ids.add(f.getId());
                    return deliveries.countUnfinishedByFreelancerIds(ids).defaultIfEmpty(0L)
                            .flatMap(n -> n > 0 ? conflict("This courier still has " + n + " unfinished delivery(ies)")
                                    : Mono.just(f));
                })
                .flatMap(f -> {
                    FreelancerStatus before = f.getStatus();
                    f.setStatus(FreelancerStatus.REVOKED);
                    f.setIsActive(false);
                    return freelancers.save(f)
                            .then(anonymise(f.getCoreUserId()))
                            .then(record(adminUserId, "FREELANCER_DELETE", "FREELANCER", id, reason, before))
                            .thenReturn(result(id, FreelancerStatus.REVOKED.name()));
                })));
    }

    public Mono<Map<String, Object>> deleteClient(UUID id, UUID adminUserId, String reason) {
        return requireReason(reason).then(Mono.defer(() -> clients.findById(id)
                .switchIfEmpty(notFound("client", id))
                .flatMap(c -> openNeeds(c).flatMap(n -> n > 0
                        ? conflict("This client still has " + n + " open delivery need(s)") : Mono.just(c)))
                .flatMap(c -> {
                    ClientStatus before = c.getStatus();
                    c.setStatus(ClientStatus.REVOKED);
                    return clients.save(c)
                            .then(anonymise(c.getCoreUserId()))
                            .then(record(adminUserId, "CLIENT_DELETE", "CLIENT", id, reason, before))
                            .thenReturn(result(id, ClientStatus.REVOKED.name()));
                })));
    }

    /** Suspend, revoke or re-activate a client — these routes used to answer 200 without changing anything. */
    public Mono<Map<String, Object>> setClientStatus(UUID id, ClientStatus status, UUID adminUserId, String reason) {
        return clients.findById(id).switchIfEmpty(notFound("client", id)).flatMap(c -> {
            ClientStatus before = c.getStatus();
            c.setStatus(status);
            return clients.save(c)
                    .then(setUserStatus(c.getCoreUserId(), status == ClientStatus.ACTIVE ? UserStatus.ACTIVE
                            : status == ClientStatus.SUSPENDED ? UserStatus.SUSPENDED : UserStatus.REVOKED))
                    .then(record(adminUserId, "CLIENT_" + status.name(), "CLIENT", id, reason, before))
                    .thenReturn(result(id, status.name()));
        });
    }

    private Mono<Long> openNeeds(GofpClient c) {
        if (c.getCoreUserId() == null) {
            return Mono.just(0L);
        }
        return needs.findAllByUserId(c.getCoreUserId()).filter(n -> OPEN_NEEDS.contains(n.getStatus())).count();
    }

    private Mono<Void> anonymise(UUID coreUserId) {
        if (coreUserId == null) {
            return Mono.empty();
        }
        return users.findByCoreUserId(coreUserId).flatMap(u -> {
            u.setFirstName("Deleted");
            u.setLastName("User");
            u.setEmail("deleted-" + u.getId() + "@deleted.invalid");
            u.setPhone(null);
            u.setCniNumber(null);
            u.setNui(null);
            u.setProfilePhotoUrl(null);
            u.setStatus(UserStatus.REVOKED);
            u.setIsActive(false);
            u.setUpdatedAt(Instant.now());
            return users.save(u);
        }).then();
    }

    private Mono<Void> setUserStatus(UUID coreUserId, UserStatus status) {
        if (coreUserId == null) {
            return Mono.empty();
        }
        return users.findByCoreUserId(coreUserId).flatMap(u -> {
            u.setStatus(status);
            u.setIsActive(status == UserStatus.ACTIVE);
            return users.save(u);
        }).then();
    }

    private Mono<Void> record(UUID admin, String action, String type, UUID id, String reason, Enum<?> before) {
        if (journal == null || admin == null) {
            return Mono.empty();
        }
        return journal.record(new IAdminActionRecorder.AdminAction(admin, action, type, id.toString(), null,
                reason, Map.of("previousStatus", String.valueOf(before))));
    }

    private static Map<String, Object> result(UUID id, String status) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("status", status);
        return m;
    }

    private static Mono<Void> requireReason(String reason) {
        return reason == null || reason.isBlank()
                ? Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "A reason is mandatory"))
                : Mono.empty();
    }

    private static <T> Mono<T> notFound(String what, UUID id) {
        return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "No " + what + " " + id));
    }

    private static <T> Mono<T> conflict(String message) {
        return Mono.error(new ResponseStatusException(HttpStatus.CONFLICT, message));
    }
}
