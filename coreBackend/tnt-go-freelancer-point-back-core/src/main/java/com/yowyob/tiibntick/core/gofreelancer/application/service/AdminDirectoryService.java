package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.in.AdminDirectoryUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpClientRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpClient;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Read side of the Go-Freelancer administration. Lists are cut in memory after the repository read: the
 * population an administrator pages through is small, and the repositories have no paged query yet.
 */
@Service
public class AdminDirectoryService implements AdminDirectoryUseCase {

    static final int MAX_PAGE_SIZE = 100;

    private final GofpFreelancerRepository freelancers;
    private final GofpClientRepository clients;
    private final GofpRelayPointRepository relayPoints;

    public AdminDirectoryService(GofpFreelancerRepository freelancers, GofpClientRepository clients,
                                 GofpRelayPointRepository relayPoints) {
        this.freelancers = freelancers;
        this.clients = clients;
        this.relayPoints = relayPoints;
    }

    @Override
    public Mono<Map<String, Object>> stats() {
        return Mono.zip(
                        freelancers.findAll().collect(Collectors.groupingBy(f -> name(f.getStatus()), TreeMap::new,
                                Collectors.counting())),
                        clients.findAll().collect(Collectors.groupingBy(c -> name(c.getStatus()), TreeMap::new,
                                Collectors.counting())),
                        relayPoints.findAll().collect(Collectors.groupingBy(r -> name(r.getStatus()), TreeMap::new,
                                Collectors.counting())))
                .map(t -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("freelancersByStatus", t.getT1());
                    m.put("freelancersTotal", total(t.getT1()));
                    m.put("clientsByStatus", t.getT2());
                    m.put("clientsTotal", total(t.getT2()));
                    m.put("relayPointsByStatus", t.getT3());
                    m.put("relayPointsTotal", total(t.getT3()));
                    return m;
                });
    }

    @Override
    public Mono<List<Map<String, Object>>> freelancers(String status, int page, int size) {
        return page(freelancers.findAll(), f -> name(f.getStatus()), GofpFreelancer::getCreatedAt, status, page, size,
                AdminDirectoryService::row);
    }

    @Override
    public Mono<Map<String, Object>> freelancer(UUID id) {
        return freelancers.findById(id).map(AdminDirectoryService::row).switchIfEmpty(notFound("freelancer", id));
    }

    @Override
    public Mono<List<Map<String, Object>>> clients(String status, int page, int size) {
        return page(clients.findAll(), c -> name(c.getStatus()), GofpClient::getCreatedAt, status, page, size,
                AdminDirectoryService::row);
    }

    @Override
    public Mono<Map<String, Object>> client(UUID id) {
        return clients.findById(id).map(AdminDirectoryService::row).switchIfEmpty(notFound("client", id));
    }

    @Override
    public Mono<List<Map<String, Object>>> relayPoints(String status, int page, int size) {
        return page(relayPoints.findAll(), r -> name(r.getStatus()), GofpRelayPoint::getCreatedAt, status, page, size,
                AdminDirectoryService::row);
    }

    @Override
    public Mono<Map<String, Object>> relayPoint(UUID id) {
        return relayPoints.findById(id).map(AdminDirectoryService::row).switchIfEmpty(notFound("relay point", id));
    }

    // ── rows: identifiers, states and counters; no address, e-mail or phone (the detail screens use the actor routes)

    static Map<String, Object> row(GofpFreelancer f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("coreFreelancerId", f.getCoreFreelancerId());
        m.put("coreUserId", f.getCoreUserId());
        m.put("commercialName", f.getCommercialName());
        m.put("status", name(f.getStatus()));
        m.put("active", f.getIsActive());
        m.put("availabilityStatus", f.getAvailabilityStatus());
        m.put("rating", f.getRating());
        m.put("totalDeliveries", f.getTotalDeliveries());
        m.put("failedDeliveries", f.getFailedDeliveries());
        m.put("remainingDeliveries", f.getRemainingDeliveries());
        m.put("subscriptionId", f.getSubscriptionId());
        m.put("createdAt", f.getCreatedAt());
        return m;
    }

    static Map<String, Object> row(GofpClient c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("coreClientId", c.getCoreClientId());
        m.put("coreUserId", c.getCoreUserId());
        m.put("status", name(c.getStatus()));
        m.put("loyaltyStatus", c.getLoyaltyStatus());
        m.put("totalOrders", c.getTotalOrders());
        m.put("rating", c.getRating());
        m.put("createdAt", c.getCreatedAt());
        return m;
    }

    static Map<String, Object> row(GofpRelayPoint r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("coreRelayPointId", r.getCoreRelayPointId());
        m.put("coreFreelancerId", r.getCoreFreelancerId());
        m.put("name", r.getName());
        m.put("status", name(r.getStatus()));
        m.put("active", r.getIsActive());
        m.put("rating", r.getRating());
        m.put("totalDeposits", r.getTotalDeposits());
        m.put("parcelCapacity", r.getParcelCapacity());
        m.put("parcelsHeld", r.getParcelsHeld());
        m.put("freePlaces", r.getFreePlaces());
        m.put("subscriptionId", r.getSubscriptionId());
        m.put("createdAt", r.getCreatedAt());
        return m;
    }

    // ── helpers ──

    private static <T> Mono<List<Map<String, Object>>> page(Flux<T> source, Function<T, String> status,
                                                            Function<T, java.time.Instant> createdAt, String wanted,
                                                            int page, int size,
                                                            Function<T, Map<String, Object>> row) {
        String filter = wanted == null || wanted.isBlank() ? null : wanted.trim().toUpperCase(Locale.ROOT);
        int n = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        long skip = (long) Math.max(0, page) * n;
        Comparator<T> newestFirst = Comparator.comparing(createdAt,
                Comparator.nullsLast(Comparator.<java.time.Instant>reverseOrder()));
        return source.filter(x -> filter == null || filter.equals(status.apply(x)))
                .sort(newestFirst)
                .skip(skip).take(n)
                .map(row)
                .collectList();
    }

    private static String name(Enum<?> e) {
        return e == null ? "UNKNOWN" : e.name();
    }

    private static long total(Map<String, Long> counts) {
        return counts.values().stream().mapToLong(Long::longValue).sum();
    }

    private static <T> Mono<T> notFound(String what, UUID id) {
        return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, what + " " + id + " not found"));
    }
}
