package com.yowyob.tiibntick.core.linkback.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on {@code @Scheduled} for the Link module's own housekeeping jobs. */
@Configuration
@EnableScheduling
public class LinkSchedulingConfig {
}
