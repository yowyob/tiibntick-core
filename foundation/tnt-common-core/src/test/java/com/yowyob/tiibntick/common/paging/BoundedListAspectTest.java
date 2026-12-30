package com.yowyob.tiibntick.common.paging;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.filter.reactive.ServerWebExchangeContextFilter;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class BoundedListAspectTest {

    @RestController
    public static class SampleController {
        @GetMapping("/all")
        public Flux<Integer> all() {
            return Flux.range(0, 100_000);
        }

        @GetMapping("/list")
        public Mono<List<Integer>> list() {
            return Mono.just(IntStream.range(0, 1000).boxed().toList());
        }

        @GetMapping("/own")
        public Flux<Integer> own(@RequestParam(defaultValue = "1000") int limit) {
            return Flux.range(0, limit);
        }

        @Unbounded("fixed catalogue")
        @GetMapping("/catalogue")
        public Flux<Integer> catalogue() {
            return Flux.range(0, 500);
        }

        @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
        public Flux<String> stream() {
            return Flux.range(0, 500).map(String::valueOf);
        }

        @GetMapping("/one")
        public Mono<String> one() {
            return Mono.just("x");
        }
    }

    WebTestClient web;

    @BeforeEach
    void setUp() {
        AspectJProxyFactory factory = new AspectJProxyFactory(new SampleController());
        factory.setProxyTargetClass(true);
        factory.addAspect(new BoundedListAspect());
        SampleController proxy = factory.getProxy();
        web = WebTestClient.bindToController(proxy).webFilter(new ServerWebExchangeContextFilter()).build();
    }

    @Test
    void anUnboundedFluxIsCutAtTheDefaultAndSaysThereIsMore() {
        web.get().uri("/all").exchange().expectStatus().isOk()
                .expectHeader().valueEquals("X-Page-Limit", "100")
                .expectHeader().valueEquals("X-Page-Offset", "0")
                .expectHeader().valueEquals("X-Has-More", "true")
                .expectBodyList(Integer.class).hasSize(100);
    }

    @Test
    void theCallerMovesTheWindowButNeverPastTheCeiling() {
        web.get().uri("/all?limit=5000&offset=10").exchange().expectStatus().isOk()
                .expectHeader().valueEquals("X-Page-Limit", "200")
                .expectBodyList(Integer.class).value(l -> {
                    assertThat(l).hasSize(200);
                    assertThat(l.get(0)).isEqualTo(10);
                });
        web.get().uri("/all?limit=3&offset=2").exchange()
                .expectBodyList(Integer.class).isEqualTo(List.of(2, 3, 4));
    }

    @Test
    void aShortListIsServedWholeWithoutHasMore() {
        web.get().uri("/all?limit=200&offset=99900").exchange()
                .expectHeader().valueEquals("X-Has-More", "false");
        web.get().uri("/list?offset=900").exchange()
                .expectHeader().valueEquals("X-Has-More", "false")
                .expectBodyList(Integer.class).hasSize(100);
    }

    @Test
    void aMonoOfListIsWindowedToo() {
        web.get().uri("/list").exchange().expectBodyList(Integer.class).hasSize(100);
    }

    @Test
    void routesWithTheirOwnPagingAreLeftAlone() {
        web.get().uri("/own").exchange().expectHeader().doesNotExist("X-Page-Limit")
                .expectBodyList(Integer.class).hasSize(1000);
        web.get().uri("/catalogue").exchange().expectBodyList(Integer.class).hasSize(500);
    }

    @Test
    void streamsAndSingleValuesAreLeftAlone() {
        web.get().uri("/one").exchange().expectBody(String.class).isEqualTo("x");
        web.get().uri("/stream").exchange().expectHeader().doesNotExist("X-Page-Limit");
    }

    @Test
    void isBoundedReadsTheSignature() throws Exception {
        assertThat(BoundedListAspect.isBounded(SampleController.class.getMethod("all"))).isTrue();
        assertThat(BoundedListAspect.isBounded(SampleController.class.getMethod("own", int.class))).isFalse();
        assertThat(BoundedListAspect.isBounded(SampleController.class.getMethod("one"))).isFalse();
    }
}
