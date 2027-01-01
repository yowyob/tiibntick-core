package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointShipmentRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.service.CounterShipmentMask;
import reactor.core.publisher.Flux;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;

/** A {@link CounterShipmentMask} for tests where nothing was taken at a counter. */
final class NoCounterShipments {

    private NoCounterShipments() {
    }

    static CounterShipmentMask mask() {
        GofpRelayPointShipmentRepository links = mock(GofpRelayPointShipmentRepository.class);
        org.mockito.Mockito.lenient().when(links.announcementIdsLinkedAmong(any())).thenReturn(Flux.empty());
        org.mockito.Mockito.lenient().when(links.needIdsLinkedAmong(any())).thenReturn(Flux.empty());
        return new CounterShipmentMask(links);
    }
}
