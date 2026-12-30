package com.yowyob.tiibntick.core.gofreelancer.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.config.WebFluxConfigurer;
import org.springframework.web.reactive.function.client.WebClient;


@Configuration
public class WebConfig implements WebFluxConfigurer {

    @Value("${tnt.gofp.kyc.verify-url:http://localhost:8080/api/v1/kyc/verify}")
    private String kycVerifyUrl;

    // The /uploads/** static handler is gone (audit 2026-12-25, F2): files are served by StoredFilesController, which
    // refuses identity documents and sends every file with the type of its content.

    /**
     * WebClient pre-configured with the KYC verification base URL.
     * Used by {@code KycVerificationAdapter} to forward documents to tnt-actor-core.
     */
    @Bean("kycWebClient")
    public WebClient kycWebClient(WebClient.Builder builder) {
        // a slow verification service must not keep registrations open indefinitely (audit 2026-12-25, GOFP-014)
        reactor.netty.http.client.HttpClient http = reactor.netty.http.client.HttpClient.create()
                .option(io.netty.channel.ChannelOption.CONNECT_TIMEOUT_MILLIS, 5_000)
                .responseTimeout(java.time.Duration.ofSeconds(30));
        return builder
                .clientConnector(new org.springframework.http.client.reactive.ReactorClientHttpConnector(http))
                .baseUrl(kycVerifyUrl)
                .codecs(configurer -> configurer
                        .defaultCodecs()
                        .maxInMemorySize(25 * 1024 * 1024)) // 25 MB — match codec limit
                .build();
    }
}
