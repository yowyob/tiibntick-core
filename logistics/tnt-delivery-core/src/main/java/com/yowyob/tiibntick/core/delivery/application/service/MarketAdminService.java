package com.yowyob.tiibntick.core.delivery.application.service;

import com.yowyob.tiibntick.core.delivery.application.port.in.MarketAdminUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.out.MarketAdminQueryPort;
import com.yowyob.tiibntick.core.delivery.domain.exception.AnnouncementNotFoundException;
import com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryNotFoundException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class MarketAdminService implements MarketAdminUseCase {

    static final int MAX_PAGE_SIZE = 100;

    private final MarketAdminQueryPort query;

    public MarketAdminService(MarketAdminQueryPort query) {
        this.query = query;
    }

    @Override
    public Mono<List<Map<String, Object>>> announcements(String status, UUID tenantId, UUID clientId, int page,
                                                         int size) {
        return query.listAnnouncements(normalise(status), tenantId, clientId, clamp(size), offset(page, size))
                .collectList();
    }

    @Override
    public Mono<Map<String, Object>> announcement(UUID announcementId) {
        return query.getAnnouncement(announcementId)
                .switchIfEmpty(Mono.error(new AnnouncementNotFoundException(announcementId)));
    }

    @Override
    public Mono<List<Map<String, Object>>> deliveries(String status, UUID tenantId, UUID senderId,
                                                      UUID deliveryPersonId, String trackingCode, int page,
                                                      int size) {
        return query.listDeliveries(normalise(status), tenantId, senderId, deliveryPersonId, trackingCode,
                clamp(size), offset(page, size)).collectList();
    }

    @Override
    public Mono<Map<String, Object>> delivery(UUID deliveryId) {
        return query.getDelivery(deliveryId).switchIfEmpty(Mono.error(new DeliveryNotFoundException(deliveryId)));
    }

    @Override
    public Mono<Map<String, Object>> stats() {
        return Mono.zip(query.countAnnouncementsByStatus(), query.countDeliveriesByStatus())
                .map(t -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("announcementsByStatus", t.getT1());
                    m.put("announcementsTotal", t.getT1().values().stream().mapToLong(Long::longValue).sum());
                    m.put("deliveriesByStatus", t.getT2());
                    m.put("deliveriesTotal", t.getT2().values().stream().mapToLong(Long::longValue).sum());
                    return m;
                });
    }

    static int clamp(int size) {
        return Math.max(1, Math.min(size, MAX_PAGE_SIZE));
    }

    static long offset(int page, int size) {
        return (long) Math.max(0, page) * clamp(size);
    }

    private static String normalise(String status) {
        return status == null || status.isBlank() ? null : status.trim().toUpperCase(java.util.Locale.ROOT);
    }
}
