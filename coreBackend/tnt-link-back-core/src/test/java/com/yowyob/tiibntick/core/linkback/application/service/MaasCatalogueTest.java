package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasEndpoint;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasScope;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Yowyob Location & Maps catalogue (D-236)")
class MaasCatalogueTest {

    private final MaasCatalogue catalogue = new MaasCatalogue();

    @Test
    @DisplayName("holds the 70 operations of the MAAS API, each once")
    void everyOperationOnce() {
        List<MaasEndpoint> all = catalogue.all();
        assertThat(all).hasSize(70);
        assertThat(all.stream().map(MaasEndpoint::id).collect(Collectors.toSet())).hasSize(70);
        assertThat(all).extracting(MaasEndpoint::tag).contains("places-controller", "routing-controller", "tiles-controller",
                "geocode-controller", "place-content-controller", "traffic-controller", "tracking-controller".replace("tracking", "position"));
    }

    @Test
    @DisplayName("the specific path wins over the template: places/search is not places/{ref}")
    void literalBeatsTemplate() {
        assertThat(catalogue.resolve("GET", List.of("places", "search")).orElseThrow().path()).isEqualTo("/places/search");
        assertThat(catalogue.resolve("GET", List.of("places", "nearby")).orElseThrow().path()).isEqualTo("/places/nearby");
        assertThat(catalogue.resolve("GET", List.of("places", "osm:n9")).orElseThrow().path()).isEqualTo("/places/{ref}");
        assertThat(catalogue.resolve("GET", List.of("places", "yow:1", "reviews")).orElseThrow().path()).isEqualTo("/places/{ref}/reviews");
        assertThat(catalogue.resolve("GET", List.of("tiles", "tilesets", "basemap", "12", "2179", "2003"))).isPresent();
    }

    @Test
    @DisplayName("method and shape must fit: unknown routes resolve to nothing")
    void unknownResolvesToNothing() {
        assertThat(catalogue.resolve("DELETE", List.of("places", "search"))).isEmpty();
        assertThat(catalogue.resolve("GET", List.of("places"))).isEmpty();
        assertThat(catalogue.resolve("GET", List.of("nope", "x"))).isEmpty();
        assertThat(catalogue.resolve("GET", List.of("places", "", "reviews"))).isEmpty();
    }

    @Test
    @DisplayName("moderation, ingestion, analytics, zone/profile/package creation are administrator-only; reading and reporting are for users")
    void scopes() {
        Set<String> admin = catalogue.of(MaasScope.ADMIN).stream().map(MaasEndpoint::id).collect(Collectors.toSet());
        assertThat(admin).hasSize(22).contains("POST /places/moderation/reviews/{reviewId}/decision",
                "POST /places/contributions/{contributionId}/approve", "POST /geo-data/regions/{sourceRegion}/ingestions",
                "GET /analytics/fleet/summary", "POST /geofence/zones", "POST /offline/packages", "POST /routing/profiles",
                "GET /moderation/pending");
        Set<String> user = catalogue.of(MaasScope.USER).stream().map(MaasEndpoint::id).collect(Collectors.toSet());
        assertThat(user).hasSize(48).contains("GET /places/nearby", "GET /places/search", "GET /places/autocomplete",
                "POST /places/contributions", "POST /places/{ref}/photos", "POST /routing/route", "GET /geofence/zones",
                "POST /traffic/incidents", "GET /tiles/tilesets/{tileSetId}/{z}/{x}/{y}");
        assertThat(user).doesNotContainAnyElementsOf(admin);
    }

    @Test
    @DisplayName("the parameters of an operation are the ones MAAS declares")
    void declaredParameters() {
        assertThat(catalogue.resolve("GET", List.of("places", "nearby")).orElseThrow().query())
                .containsExactlyInAnyOrder("lat", "lon", "radiusMeters");
        assertThat(catalogue.resolve("GET", List.of("places", "search")).orElseThrow().query())
                .containsExactlyInAnyOrder("query", "lat", "lon", "category", "radiusMeters");
        assertThat(catalogue.resolve("POST", List.of("routing", "route")).orElseThrow().body()).isTrue();
    }
}
