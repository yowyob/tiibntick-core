package com.yowyob.tiibntick.core.linkback.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Yowyob Location &amp; Maps Platform (MAAS) as Link reaches it (D-236). Same keys as the Go/POINT maps ({@code tnt.maas.*},
 * D-226 / D-234): one MAAS, one Kernel client.
 */
@Getter
@Setter
@ConfigurationProperties("tnt.maas")
public class LinkMaasProperties {

    private String baseUrl = "https://map.yowyob.com/maas-api/v1";
    private String clientId = "";
    private String apiKey = "";
    private int connectTimeoutMs = 3000;
    /** Read timeout between two chunks: a long download is fine as long as data keeps coming. */
    private int readTimeoutSeconds = 30;
    /** Server-side cache of the relay (D-237): off with {@code false}; weight in MiB of the answers it keeps. */
    private boolean relayCacheEnabled = true;
    private int relayCacheMb = 64;
}
