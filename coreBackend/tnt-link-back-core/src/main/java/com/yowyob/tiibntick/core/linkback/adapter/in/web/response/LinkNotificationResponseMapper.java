package com.yowyob.tiibntick.core.linkback.adapter.in.web.response;

import com.yowyob.tiibntick.core.notify.domain.model.Notification;

public final class LinkNotificationResponseMapper {

    private LinkNotificationResponseMapper() {
    }

    public static LinkNotificationResponse toResponse(
            com.yowyob.tiibntick.core.linkback.application.port.in.ManageNotificationReceiptsUseCase.Receipt receipt) {
        return toResponse(receipt.notification(), receipt.readAt());
    }

    public static LinkNotificationResponse toResponse(Notification notification) {
        return toResponse(notification, null);
    }

    private static LinkNotificationResponse toResponse(Notification notification, java.time.Instant readAt) {
        return new LinkNotificationResponse(
                notification.getId().value(),
                notification.getChannel().name(),
                notification.getPriority().name(),
                notification.getContent(),
                notification.getStatus().name(),
                notification.getCreatedAt(),
                notification.getSentAt(),
                readAt != null,
                readAt
        );
    }
}
