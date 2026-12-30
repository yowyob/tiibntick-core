package com.yowyob.tiibntick.core.gofreelancer.adapter.out.storage;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.FileStoragePort;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import reactor.test.StepVerifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Audit 2026-12-25, F2 (GOFPM-005/006): what may be stored, where, and what is readable without being signed in. */
@DisplayName("F2 — stockage des fichiers : contenu reconnu, zone privée, taille")
class LocalFileStorageAdapterTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D, 'I', 'H', 'D', 'R'};
    private static final byte[] HTML = "<html><script>alert(1)</script></html>".getBytes();

    private final LocalFileStorageAdapter storage = new LocalFileStorageAdapter(1024);
    private final List<Path> created = new ArrayList<>();

    @AfterEach
    void clean() throws Exception {
        for (Path p : created) Files.deleteIfExists(p);
    }

    private String save(byte[] bytes, String prefix) {
        String url = storage.saveBytes(bytes, prefix, "html").block();
        created.add(Paths.get(url.startsWith(FileStoragePort.PRIVATE_URL_BASE)
                ? "uploads/private/" + url.substring(FileStoragePort.PRIVATE_URL_BASE.length()) : url));
        return url;
    }

    @Test
    @DisplayName("le contenu décide du type : un HTML déguisé est refusé (415), l'extension demandée est ignorée")
    void contentDecidesTheType() {
        StepVerifier.create(storage.saveBytes(HTML, "profile_photo", "html"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(415))
                .verify();
        assertThat(save(PNG, "profile_photo")).startsWith("uploads/images/profile_photo_").endsWith(".png");
    }

    @Test
    @DisplayName("au-delà de la taille permise : 413")
    void oversizedIsRefused() {
        byte[] big = new byte[2048];
        System.arraycopy(PNG, 0, big, 0, PNG.length);
        StepVerifier.create(storage.saveBytes(big, "profile_photo", "png"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(413))
                .verify();
    }

    @Test
    @DisplayName("pièces d'identité : zone privée, jamais servies par la route publique")
    void identityDocumentsAreNeverPublic() {
        String url = save(PNG, "cni_recto");
        assertThat(url).startsWith(FileStoragePort.PRIVATE_URL_BASE);
        String name = url.substring(FileStoragePort.PRIVATE_URL_BASE.length());

        StepVerifier.create(storage.openPublic(name)).verifyComplete();           // not served without a session
        StepVerifier.create(storage.openPrivate(name)).assertNext(f -> assertThat(f).isNotNull()).verifyComplete();
    }

    @Test
    @DisplayName("un nom contenant un chemin n'ouvre rien")
    void pathTraversalOpensNothing() {
        StepVerifier.create(storage.openPrivate("../../etc/passwd")).verifyComplete();
        StepVerifier.create(storage.openPublic("..%2F..%2Fpom.xml")).verifyComplete();
        StepVerifier.create(storage.deleteFile("../pom.xml")).expectNext(false).verifyComplete();
    }

    @Test
    @DisplayName("base64 invalide : 400, pas de chaîne vide silencieuse")
    void invalidBase64IsRefused() {
        StepVerifier.create(storage.saveBase64Image("data:image/png;base64,@@@", "profile_photo"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(400))
                .verify();
        String url = storage.saveBase64Image("data:image/png;base64," + Base64.getEncoder().encodeToString(PNG), "profile_photo").block();
        created.add(Paths.get(url));
        assertThat(url).endsWith(".png");
    }
}
