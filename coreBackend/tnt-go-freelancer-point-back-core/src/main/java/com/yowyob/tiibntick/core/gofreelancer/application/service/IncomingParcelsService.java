package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.geo.application.port.in.IManageAddressUseCase;
import com.yowyob.tiibntick.core.geo.domain.exception.GeoNotFoundException;
import com.yowyob.tiibntick.core.geo.domain.model.Address;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.IncomingParcelsUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort.CoreDeliveryState;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IncomingParcelQueryPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IncomingParcelQueryPort.Row;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The parcels sent to the caller (LA-1ter, D-310). The caller's account gives their e-mail; the needs holding that e-mail
 * (ignoring case and spaces) and already having a delivery are read page by page, then each delivery is checked in the
 * core <em>in the caller's space</em>: a delivery the core does not know in that space is dropped, which is what keeps
 * one space from listing another's parcels. A caller without an account row, without an e-mail, or with no parcel
 * gets an empty page, never a 404.
 *
 * <p>Nothing here reads, derives or returns a handover code: only whether the recipient has one to wait for. The owner
 * is shown by name only (never phone nor e-mail).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IncomingParcelsService implements IncomingParcelsUseCase {

    /** Hard stop on the page number so that {@code page * size} stays a sane offset. */
    static final int MAX_PAGE = 10_000;

    private final GofpUserRepository users;
    private final IncomingParcelQueryPort query;
    private final IDeliveryLifecyclePort core;
    private final IManageAddressUseCase addresses;
    private final GofpRelayPointRepository relayPoints;

    @Override
    public Mono<IncomingPage> incoming(UUID callerUserId, UUID tenantId, int page, int size) {
        int p = Math.max(0, Math.min(page, MAX_PAGE));
        int s = size <= 0 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        UUID tenant = tenantId != null ? tenantId : TenantContextHolder.PLATFORM_TENANT;
        IncomingPage empty = new IncomingPage(List.of(), p, s, false);
        if (callerUserId == null) {
            return Mono.just(empty);
        }
        return users.findByCoreUserId(callerUserId)
                .map(u -> new String[] {u.getEmail() == null || u.getEmail().isBlank() ? null : u.getEmail().strip(), u.getPhone()})
                .flatMap(contacts -> query.findSentTo(callerUserId, contacts[0], contacts[1], s + 1, (long) p * s)
                        .collectList()
                        .flatMap(rows -> {
                            boolean more = rows.size() > s;
                            List<Row> pageRows = more ? rows.subList(0, s) : rows;
                            return Flux.fromIterable(pageRows).concatMap(r -> view(tenant, r))
                                    .collectList()
                                    .map(items -> new IncomingPage(items, p, s, more));
                        }))
                .defaultIfEmpty(empty);
    }

    private Mono<IncomingParcel> view(UUID tenant, Row row) {
        return core.findState(tenant, row.deliveryId())
                .flatMap(state -> Mono.zip(arrival(tenant, row), ownerName(row))
                        .map(t -> new IncomingParcel(row.deliveryId(), row.needId(), simplified(state.statusValue(), state),
                                row.title(), state.trackingCode(), t.getT1(),
                                state.deliveryWindowEnd() != null ? state.deliveryWindowEnd() : state.deliveryWindowStart(),
                                t.getT2().orElse(null), codeState(state.statusValue()))))
                .onErrorResume(e -> {
                    log.warn("INCOMING_PARCEL_SKIPPED delivery={}: {}", row.deliveryId(), e.toString());
                    return Mono.empty();
                });
    }

    private Mono<Arrival> arrival(UUID tenant, Row row) {
        if (row.targetRelayPointId() != null) {
            return relayPoints.findById(row.targetRelayPointId())
                    .switchIfEmpty(Mono.defer(() -> relayPoints.findByCoreRelayPointId(row.targetRelayPointId())))
                    .map(rp -> new Arrival(Arrival.RELAY_POINT, rp.getId(), rp.getName() == null ? "" : rp.getName()))
                    .switchIfEmpty(Mono.fromSupplier(() -> new Arrival(Arrival.RELAY_POINT, row.targetRelayPointId(), "")));
        }
        if (row.deliveryAddressId() == null) {
            return Mono.just(new Arrival(Arrival.ADDRESS, null, ""));
        }
        return addresses.findById(tenant, row.deliveryAddressId())
                .map(a -> new Arrival(Arrival.ADDRESS, null, text(a)))
                .onErrorResume(GeoNotFoundException.class, e -> Mono.empty())
                .defaultIfEmpty(new Arrival(Arrival.ADDRESS, null, ""));
    }

    /** Landmark (or street), district, city: enough to recognise the place, never coordinates. */
    static String text(Address a) {
        List<String> parts = new ArrayList<>();
        parts.add(a.landmark() != null ? a.landmark() : a.street());
        parts.add(a.district());
        parts.add(a.city());
        return parts.stream().filter(x -> x != null && !x.isBlank()).collect(java.util.stream.Collectors.joining(", "));
    }

    /** Name of the person who sent the parcel; falls back on the sender name typed in the need; empty if none. */
    private Mono<Optional<String>> ownerName(Row row) {
        Mono<Optional<String>> account = row.ownerUserId() == null ? Mono.just(Optional.empty())
                : users.findByCoreUserId(row.ownerUserId())
                        .map(u -> Optional.ofNullable(NeedAnnouncementService.fullName(u.getFirstName(), u.getLastName())))
                        .defaultIfEmpty(Optional.empty());
        return account.map(n -> n.isPresent() ? n
                : Optional.ofNullable(NeedAnnouncementService.fullName(row.senderFirstName(), row.senderLastName())));
    }

    /** The seven states the recipient's screen needs, from the thirteen of the core. */
    static String simplified(DeliveryStatus status, CoreDeliveryState state) {
        if (status == null) {
            return "PREPARING";
        }
        return switch (status) {
            case CREATED, ASSIGNED -> "PREPARING";
            case PICKED_UP, IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERY_ATTEMPT_FAILED, INCIDENT_HANDOVER -> "ON_THE_WAY";
            case AT_RELAY_HUB -> "AT_RELAY";
            case DELIVERED -> "DELIVERED";
            case INCIDENT_REPORTED, PAUSED_BY_INCIDENT -> "ON_HOLD";
            case FAILED -> "FAILED";
            case CANCELLED -> "CANCELLED";
        };
    }

    /** Whether the recipient still has a delivery code to wait for; never the code itself. */
    static String codeState(DeliveryStatus status) {
        DeliveryStatus s = status == null ? DeliveryStatus.CREATED : status;
        return switch (s) {
            case DELIVERED -> USED;
            case CANCELLED, FAILED -> NOT_NEEDED;
            default -> TO_EXPECT;
        };
    }
}
