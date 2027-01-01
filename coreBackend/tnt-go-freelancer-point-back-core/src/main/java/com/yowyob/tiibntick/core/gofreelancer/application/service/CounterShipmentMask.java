package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AnnouncementResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.DeliveryNeedResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointShipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * D-422 — the shipments taken at a relay point belong to that point, not to the Kernel account of the person who typed them:
 * they are left out of that person's <em>client</em> lists (their GO profile). Couriers still see them in the open
 * announcements, and the point reads them through its own routes.
 */
@Component
@RequiredArgsConstructor
public class CounterShipmentMask {

    private final GofpRelayPointShipmentRepository links;

    public Flux<AnnouncementResponseDTO> announcements(Flux<AnnouncementResponseDTO> listed) {
        return listed.collectList().flatMapMany(all -> {
            Set<UUID> ids = all.stream().map(AnnouncementResponseDTO::getId).filter(java.util.Objects::nonNull)
                    .collect(Collectors.toSet());
            return links.announcementIdsLinkedAmong(ids).collect(Collectors.toCollection(HashSet::new))
                    .flatMapMany(counter -> Flux.fromIterable(all.stream()
                            .filter(a -> !counter.contains(a.getId())).toList()));
        });
    }

    public Flux<DeliveryNeedResponseDTO> needs(Flux<DeliveryNeedResponseDTO> listed) {
        return listed.collectList().flatMapMany((List<DeliveryNeedResponseDTO> all) -> {
            Set<UUID> ids = all.stream().map(DeliveryNeedResponseDTO::getId).filter(java.util.Objects::nonNull)
                    .collect(Collectors.toSet());
            return links.needIdsLinkedAmong(ids).collect(Collectors.toCollection(HashSet::new))
                    .flatMapMany(counter -> Flux.fromIterable(all.stream()
                            .filter(n -> !counter.contains(n.getId())).toList()));
        });
    }
}
