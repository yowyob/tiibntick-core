package com.yowyob.tiibntick.core.realtime.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.realtime.application.port.out.IDeliveryTopicAccess;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Who may subscribe to which STOMP topic (audit 2026-12-25, F3). The rules follow the topic families of
 * {@code BroadcastTopic}:
 * <ul>
 *   <li>{@code /topic/user/{id}}: that user only; {@code /topic/presence|geofence/{tenant}}: that tenant;
 *       {@code /topic/agency/{id}}: that agency; {@code /topic/fleet/{org}[/sub/..]}: the owner of that fleet;</li>
 *   <li>{@code /topic/delivery|reroute/{delivery}}: a party of the delivery or staff (asked to
 *       {@link IDeliveryTopicAccess});</li>
 *   <li>{@code /topic/tracking/{code}}: any signed-in account — the tracking code is the secret and the events are
 *       the masked public view; {@code /topic/link/tile/{geohash}}: any signed-in account;</li>
 *   <li>everything else is refused.</li>
 * </ul>
 */
@Component
public class TopicAccessPolicy {

    private final ObjectProvider<IDeliveryTopicAccess> deliveries;

    public TopicAccessPolicy(ObjectProvider<IDeliveryTopicAccess> deliveries) {
        this.deliveries = deliveries;
    }

    public Mono<Boolean> mayListen(TntSecurityContext ctx, String destination) {
        if (ctx == null || !ctx.isFullyAuthenticated() || destination == null || !destination.startsWith("/topic/")) {
            return Mono.just(false);
        }
        String[] parts = destination.substring("/topic/".length()).split("/");
        if (parts.length < 2 || parts[1].isBlank()) {
            return Mono.just(false);
        }
        String family = parts[0];
        String id = parts[1];
        return switch (family) {
            case "user" -> Mono.just(id.equals(String.valueOf(ctx.userId())));
            case "presence", "geofence" -> Mono.just(id.equals(String.valueOf(ctx.tenantId())));
            case "agency" -> Mono.just(ctx.agencyId() != null && id.equals(ctx.agencyId().toString()));
            case "fleet" -> Mono.just(id.equals(String.valueOf(ctx.userId()))
                    || (ctx.organizationId() != null && id.equals(ctx.organizationId().toString())));
            case "tracking" -> Mono.just(true);
            case "link" -> Mono.just("tile".equals(id));
            case "delivery", "reroute" -> {
                IDeliveryTopicAccess access = deliveries.getIfAvailable();
                yield access == null ? Mono.just(false)
                        : access.mayFollow(ctx, id).onErrorReturn(false).defaultIfEmpty(false);
            }
            default -> Mono.just(false);
        };
    }
}
