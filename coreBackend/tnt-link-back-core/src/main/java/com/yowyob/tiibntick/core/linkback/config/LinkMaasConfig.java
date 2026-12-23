package com.yowyob.tiibntick.core.linkback.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.util.concurrent.TimeUnit;

/** WebClient of the Yowyob Location &amp; Maps Platform for Link (D-236). The user's token is added per call by the adapter. */
@Slf4j
@Configuration
@EnableConfigurationProperties(LinkMaasProperties.class)
public class LinkMaasConfig {

    /** Offline packages and vector tiles can be large: the default 256 KB codec limit is lifted for this client only. */
    private static final int MAX_BODY_BYTES = 8 * 1024 * 1024;

    @Bean("linkMaasWebClient")
    public WebClient linkMaasWebClient(LinkMaasProperties props) {
        HttpClient http = HttpClient.create()
                .compress(true)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, props.getConnectTimeoutMs())
                .doOnConnected(c -> c.addHandlerLast(new ReadTimeoutHandler(props.getReadTimeoutSeconds(), TimeUnit.SECONDS)));
        WebClient.Builder builder = WebClient.builder();
        if (props.getClientId() != null && !props.getClientId().isBlank()
                && props.getApiKey() != null && !props.getApiKey().isBlank()) {
            builder.defaultHeader("X-Client-Id", props.getClientId().trim())
                    .defaultHeader("X-Api-Key", props.getApiKey().trim());
        } else {
            log.warn("tnt.maas.client-id / api-key are empty: Yowyob Location & Maps will answer 401 CLIENT_CREDENTIALS_REQUIRED");
        }
        return builder.baseUrl(props.getBaseUrl())
                .clientConnector(new ReactorClientHttpConnector(http))
                .exchangeStrategies(ExchangeStrategies.builder().codecs(c -> c.defaultCodecs().maxInMemorySize(MAX_BODY_BYTES)).build())
                .build();
    }
}
