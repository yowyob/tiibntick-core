package com.yowyob.tiibntick.core.gofreelancer.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** Yowyob Location &amp; Maps Platform (MAAS), D-226. */
@Getter
@Setter
@ConfigurationProperties("tnt.maas")
public class GofpMapsProperties {

    /** Base address of the MAAS API, without a trailing slash. */
    private String baseUrl = "https://map.yowyob.com/maas-api/v1";

    /**
     * Credentials of the Kernel client the users' tokens are issued for ({@code X-Client-Id} / {@code X-Api-Key}). MAAS
     * answers 401 {@code CLIENT_CREDENTIALS_REQUIRED} without them, whatever the user's token. They default to the
     * Kernel client of the Core ({@code tnt.kernel.client-id} / {@code api-key}); never logged, never sent to a browser.
     */
    private String clientId = "";
    private String apiKey = "";

    private int connectTimeoutMs = 3000;
    private int readTimeoutSeconds = 10;

    /** Weight limit of the tile cache, in megabytes: the quota of {@code tibntick-backend} is shared by every user. */
    private int tileCacheMb = 64;
    private int tileCacheMinutes = 60;
    private int styleCacheMinutes = 10;

    /** Tile sets the Core relays; the others (traffic, safety zones…) depend on the organization and are not offered. */
    private List<String> tileSets = List.of("basemap");

    /** Named styles the Core relays. */
    private List<String> styles = List.of("basemap");
}
