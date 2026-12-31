package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.RelayPointVisualsRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.FileStoragePort;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayPointVisuals;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("D-403 — the six pictures of a relay point")
class RelayPointPhotoServiceTest {

    static final UUID HUB = UUID.fromString("bbbbbbbb-0000-0000-0000-000000000403");
    static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x01, 0x02};

    private final RelayPointVisualsRepository repo = mock(RelayPointVisualsRepository.class);
    private final FileStoragePort storage = mock(FileStoragePort.class);
    private final RelayPointPhotoService service = new RelayPointPhotoService(repo, storage, 1024);
    private final AtomicInteger counter = new AtomicInteger();

    private static FilePart part(byte[] bytes) {
        FilePart f = mock(FilePart.class);
        when(f.content()).thenReturn(Flux.just(new DefaultDataBufferFactory().wrap(bytes)));
        return f;
    }

    private RelayPointVisuals stored(RelayPointVisuals v) {
        when(repo.findByCoreRelayPointId(HUB)).thenReturn(Mono.just(v));
        when(repo.save(any(RelayPointVisuals.class))).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(storage.saveBytes(any(), any(), any())).thenAnswer(i -> Mono.just("uploads/images/point_" + counter.incrementAndGet() + ".jpg"));
        when(storage.deleteFile(any())).thenReturn(Mono.just(true));
        return v;
    }

    private RelayPointVisuals visuals() {
        return RelayPointVisuals.builder().id(UUID.randomUUID()).coreRelayPointId(HUB).build();
    }

    @Test
    @DisplayName("six pictures in all: storefront and shop count, the seventh is refused")
    void sixInAll() {
        RelayPointVisuals v = stored(visuals());
        v.setStorefrontPhotoUrl("uploads/images/devanture_1.jpg");
        v.setShopPhotoUrl("uploads/images/interieur_1.jpg");
        for (int i = 0; i < 4; i++) {
            StepVerifier.create(service.add(HUB, part(JPEG))).expectNextCount(1).verifyComplete();
        }
        assertThat(v.photoUrlList()).hasSize(6).first().isEqualTo("uploads/images/devanture_1.jpg");
        StepVerifier.create(service.add(HUB, part(JPEG)))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(400))
                .verify();
        assertThat(v.photoUrlList()).hasSize(6);
    }

    @Test
    @DisplayName("a file that is not a JPEG or PNG image is refused and nothing is stored")
    void onlyImages() {
        stored(visuals());
        StepVerifier.create(service.add(HUB, part("%PDF-1.4".getBytes())))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(415))
                .verify();
        org.mockito.Mockito.verify(storage, org.mockito.Mockito.never()).saveBytes(any(), any(), any());
    }

    @Test
    @DisplayName("a file over the size limit is a 413")
    void tooBig() {
        stored(visuals());
        byte[] big = new byte[2000];
        big[0] = (byte) 0xFF; big[1] = (byte) 0xD8; big[2] = (byte) 0xFF;
        StepVerifier.create(service.add(HUB, part(big)))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(413))
                .verify();
    }

    @Test
    @DisplayName("a relay point without row yet gets one with its first picture")
    void firstPictureCreatesTheRow() {
        when(repo.findByCoreRelayPointId(HUB)).thenReturn(Mono.empty());
        when(repo.save(any(RelayPointVisuals.class))).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(storage.saveBytes(any(), any(), any())).thenReturn(Mono.just("uploads/images/point_a.jpg"));
        StepVerifier.create(service.add(HUB, part(JPEG)))
                .assertNext(v -> {
                    assertThat(v.getCoreRelayPointId()).isEqualTo(HUB);
                    assertThat(v.photoUrlList()).containsExactly("uploads/images/point_a.jpg");
                }).verifyComplete();
    }

    @Test
    @DisplayName("removing by file name clears the right slot and deletes the file; unknown name is refused")
    void remove() {
        RelayPointVisuals v = stored(visuals());
        v.setStorefrontPhotoUrl("uploads/images/devanture_1.jpg");
        v.setGalleryPhotoUrls("uploads/images/point_1.jpg\nuploads/images/point_2.jpg");
        StepVerifier.create(service.remove(HUB, "point_1.jpg")).expectNextCount(1).verifyComplete();
        assertThat(v.photoUrlList()).containsExactly("uploads/images/devanture_1.jpg", "uploads/images/point_2.jpg");
        verify(storage).deleteFile("uploads/images/point_1.jpg");
        StepVerifier.create(service.remove(HUB, "devanture_1.jpg")).expectNextCount(1).verifyComplete();
        assertThat(v.getStorefrontPhotoUrl()).isNull();
        StepVerifier.create(service.remove(HUB, "nope.jpg")).expectError(IllegalArgumentException.class).verify();
    }

    @Test
    @DisplayName("photosOf reads the pictures of many points at once and skips the points without picture")
    void photosOfMany() {
        UUID other = UUID.randomUUID();
        RelayPointVisuals a = visuals();
        a.setShopPhotoUrl("uploads/images/interieur_9.jpg");
        RelayPointVisuals none = RelayPointVisuals.builder().id(UUID.randomUUID()).coreRelayPointId(other).build();
        when(repo.findByCoreRelayPointIdIn(any())).thenReturn(Flux.just(a, none));
        StepVerifier.create(service.photosOf(List.of(HUB, other)))
                .assertNext(m -> assertThat(m).containsOnlyKeys(HUB))
                .verifyComplete();
    }

    @Test
    @DisplayName("the JSON of the visuals lists photoUrls (storefront, shop, gallery) and hides the raw column")
    void jsonShape() throws Exception {
        RelayPointVisuals v = visuals();
        v.setStorefrontPhotoUrl("a.jpg");
        v.setGalleryPhotoUrls("b.jpg\nc.jpg");
        String json = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(v);
        assertThat(json).contains("\"photoUrls\":[\"a.jpg\",\"b.jpg\",\"c.jpg\"]").doesNotContain("galleryPhotoUrls");
    }
}
