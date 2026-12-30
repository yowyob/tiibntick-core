package com.yowyob.tiibntick.core.billing.cost.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories;

/**
 * Spring auto-configuration for the tnt-billing-cost module.
 *
 * <p> — Added R2DBC repository scan for FleetCostParameters persistence.
 *
 * @author MANFOUO Braun
 */
@Configuration
@ComponentScan(basePackages = "com.yowyob.tiibntick.core.billing.cost")
@EnableR2dbcRepositories(
        basePackages = "com.yowyob.tiibntick.core.billing.cost.adapter.out.persistence.repository"
)
public class CostModuleConfig {
}
