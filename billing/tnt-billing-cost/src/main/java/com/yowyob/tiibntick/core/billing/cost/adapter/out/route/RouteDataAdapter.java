package com.yowyob.tiibntick.core.billing.cost.adapter.out.route;

import com.yowyob.tiibntick.core.billing.cost.application.port.out.IRouteDataPort;
import com.yowyob.tiibntick.core.billing.cost.domain.enums.RoadType;
import com.yowyob.tiibntick.core.billing.cost.domain.enums.WeatherCondition;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Route data of a mission for the cost engine.
 *
 * <p>The previous adapter called four HTTP routes on the application itself ({@code /routes/missions/{id}/distance},
 * {@code .../duration}, {@code .../road-type}, {@code /weather/missions/{id}}); none of them exists, so every call
 * failed and the engine silently priced the mission with an invented 5 km, 20 min, paved urban road and clear
 * weather (audit 2026-12-25, BOOT-007). Until a real in-process source is wired, the adapter says plainly that it
 * knows nothing: it answers empty, and the engine then prices with the explicit {@code UNKNOWN} values (documented
 * conservative road factor, neutral weather factor) and logs that the cost is an estimate. A caller that knows the
 * road type or the weather passes them in the command and never reaches this adapter.</p>
 *
 * @author MANFOUO Braun
 */
@Slf4j
@Component
public class RouteDataAdapter implements IRouteDataPort {

    @Override
    public Mono<Double> getRouteDistanceKm(String missionId) {
        return Mono.empty();
    }

    @Override
    public Mono<Integer> getRouteDurationMin(String missionId) {
        return Mono.empty();
    }

    @Override
    public Mono<RoadType> getDominantRoadType(String missionId) {
        log.debug("No route data source for mission {}: road type stays UNKNOWN", missionId);
        return Mono.empty();
    }

    @Override
    public Mono<WeatherCondition> getWeatherCondition(String missionId, UUID tenantId) {
        log.debug("No weather source for mission {}: weather stays UNKNOWN", missionId);
        return Mono.empty();
    }
}
