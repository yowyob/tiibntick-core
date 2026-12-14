package com.yowyob.tiibntick.bootstrap.config;

import org.junit.jupiter.api.Test;
import org.springframework.http.server.PathContainer;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import java.lang.reflect.Field;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * D-137: parcel tracking by code is public ("no account"). Reads the real {@code BASE_PUBLIC_PATHS} of
 * {@link TntSecurityConfig} and checks, with Spring's own path matcher, that this one read route is open and that
 * nothing around it is. (The full-context counterpart, {@code PublicPathsSecurityIntegrationTest}, needs PostGIS.)
 */
class PublicTrackingPathMatchTest {

    private static final String TENANT = "00000000-0000-0000-0000-000000000001";

    @SuppressWarnings("unchecked")
    private static List<PathPattern> publicPatterns() throws Exception {
        Field f = TntSecurityConfig.class.getDeclaredField("BASE_PUBLIC_PATHS");
        f.setAccessible(true);
        PathPatternParser parser = new PathPatternParser();
        return ((List<String>) f.get(null)).stream().map(parser::parse).toList();
    }

    private static boolean isPublic(String path) throws Exception {
        PathContainer container = PathContainer.parsePath(path);
        return publicPatterns().stream().anyMatch(p -> p.matches(container));
    }

    @Test
    void trackingByCodeIsPublic() throws Exception {
        assertThat(isPublic("/api/v1/tenants/" + TENANT + "/deliveries/track/TNT-20261214-8VHCNQQ2")).isTrue();
        assertThat(isPublic("/api/v1/tenants/" + TENANT + "/deliveries/track/tnt-20261214-8vhcnqq2")).isTrue();
    }

    @Test
    void theDeliveriesAroundTheTrackingRouteStayPrivate() throws Exception {
        assertThat(isPublic("/api/v1/tenants/" + TENANT + "/deliveries")).isFalse();
        assertThat(isPublic("/api/v1/tenants/" + TENANT + "/deliveries/track")).isFalse();
        assertThat(isPublic("/api/v1/tenants/" + TENANT + "/deliveries/track/A/extra")).isFalse();
        assertThat(isPublic("/api/v1/tenants/" + TENANT + "/deliveries/sender/" + TENANT)).isFalse();
        assertThat(isPublic("/api/v1/tenants/" + TENANT + "/deliveries/" + TENANT)).isFalse();
        assertThat(isPublic("/api/v1/tenants/" + TENANT + "/delivery-announcements/open")).isFalse();
    }
}
