package com.yowyob.tiibntick.core.gofreelancer.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.util.concurrent.TimeUnit;

/** WebClient of the Yowyob Location &amp; Maps Platform (D-226). The user's token is added per call by the adapter. */
@Configuration
public class GofpMapsConfig {

    /** A vector tile weighs up to a few hundred kilobytes; the default 256 KB codec limit would cut some of them. */
    private static final int MAX_BODY_BYTES = 8 * 1024 * 1024;

    @Bean("maasWebClient")
    public WebClient maasWebClient(GofpMapsProperties props) {
        HttpClient http = HttpClient.create()
                .compress(true)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, props.getConnectTimeoutMs())
                .doOnConnected(c -> c.addHandlerLast(
                        new ReadTimeoutHandler(props.getReadTimeoutSeconds(), TimeUnit.SECONDS)));
        return WebClient.builder()
                .baseUrl(props.getBaseUrl())
                .clientConnector(new ReactorClientHttpConnector(http))
                .exchangeStrategies(ExchangeStrategies.builder()
                        .codecs(c -> c.defaultCodecs().maxInMemorySize(MAX_BODY_BYTES)).build())
                .build();
    }
}
