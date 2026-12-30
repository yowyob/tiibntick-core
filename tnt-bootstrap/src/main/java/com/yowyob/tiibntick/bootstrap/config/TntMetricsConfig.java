package com.yowyob.tiibntick.bootstrap.config;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.micrometer.metrics.autoconfigure.MeterRegistryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Micrometer metrics configuration for TiiBnTick Core.
 * <p>
 * Registers custom application-level counters and timers exposed via
 * {@code /actuator/prometheus} and collected by Prometheus.
 * <p>
 * v2.1 changes: Added {@code tntDisputesOpenedCounter} and {@code tntDisputeResolutionTimer}
 * for the tnt-dispute-core module.
 *
 * @author MANFOUO Braun
 */
@Slf4j
@Configuration
public class TntMetricsConfig {

    @Bean
    public MeterRegistryCustomizer<MeterRegistry> tntMeterRegistryCustomizer() {
        return registry -> registry.config()
                .commonTags("application", "tiibntick-core", "solution", "TNT");
    }

    // The seven counters and timers that used to be declared here (missions, route optimisation, Kalman ETA,
    // DSL evaluation, Kernel calls, disputes) were never incremented and published flat zeros (BOOT-016). A meter
    // now lives in the code path it measures: tnt.disputes.opened.total (dispute-core) and
    // tnt.wallet.exceptions.total (billing-wallet); the outbox, DLQ and breaker meters come from their own modules.
}
