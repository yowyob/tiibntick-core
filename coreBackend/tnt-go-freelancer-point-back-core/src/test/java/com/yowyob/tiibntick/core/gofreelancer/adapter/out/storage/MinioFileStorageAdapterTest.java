package com.yowyob.tiibntick.core.gofreelancer.adapter.out.storage;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.FileStoragePort;
import com.yowyob.tiibntick.core.media.domain.exception.StorageException;
import com.yowyob.tiibntick.core.media.port.outbound.IObjectStorageClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-404 — the pictures and documents go to MinIO, keep the same paths, and fall back to the disk when MinIO is down. */
@DisplayName("D-404 — stockage MinIO avec repli sur le disque")
class MinioFileStorageAdapterTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F', 0, 1};
    private static final byte[] PDF = "%PDF-1.4 hello world".getBytes();

    private final IObjectStorageClient minio = mock(IObjectStorageClient.class);
    private final LocalFileStorageAdapter disk = new LocalFileStorageAdapter(1024);
    private final MinioFileStorageAdapter storage = new MinioFileStorageAdapter(minio, disk, "pics", "docs", 60);
    private final List<Path> created = new ArrayList<>();

    @AfterEach
    void clean() throws Exception {
        for (Path p : created) Files.deleteIfExists(p);
    }

    private void minioUp() {
        when(minio.ensureBucketExists(anyString())).thenReturn(Mono.empty());
        when(minio.upload(anyString(), anyString(), any(), anyString())).thenReturn(Mono.just("etag"));
    }

    private static Path onDisk(String url) {
        return Paths.get(url.startsWith(FileStoragePort.PRIVATE_URL_BASE)
                ? "uploads/private/" + url.substring(FileStoragePort.PRIVATE_URL_BASE.length()) : url);
    }

    @Test
    @DisplayName("une photo part dans le seau des images, le chemin rendu est celui de toujours, rien n'est écrit sur le disque")
    void pictureGoesToMinio() {
        minioUp();
        String url = storage.saveBytes(JPEG, "point", "jpg").block();
        assertThat(url).startsWith("uploads/images/point_").endsWith(".jpg");
        assertThat(Files.exists(onDisk(url))).isFalse();
        verify(minio).upload(eq("pics"), eq(url.substring(url.lastIndexOf('/') + 1)), eq(JPEG), eq("image/jpeg"));
        verify(minio).ensureBucketExists("pics");
        verify(minio).ensureBucketExists("docs");
    }

    @Test
    @DisplayName("une pièce d'identité part dans le seau privé et garde son chemin privé")
    void documentGoesToThePrivateBucket() {
        minioUp();
        String url = storage.saveBytes(PDF, "cni_recto", "pdf").block();
        assertThat(url).startsWith(FileStoragePort.PRIVATE_URL_BASE).endsWith(".pdf");
        verify(minio).upload(eq("docs"), eq(url.substring(url.lastIndexOf('/') + 1)), eq(PDF), eq("application/pdf"));
    }

    @Test
    @DisplayName("un contenu refusé (HTML déguisé) l'est avant tout envoi à MinIO")
    void refusedBeforeMinio() {
        minioUp();
        StepVerifier.create(storage.saveBytes("<html></html>".getBytes(), "point", "html"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(415))
                .verify();
        verify(minio, never()).upload(anyString(), anyString(), any(), anyString());
    }

    @Test
    @DisplayName("MinIO en panne : le fichier va sur le disque, l'envoi réussit, et MinIO est laissé tranquille ensuite")
    void fallsBackToDiskWhenMinioIsDown() throws Exception {
        when(minio.ensureBucketExists(anyString())).thenReturn(Mono.error(new StorageException("down", new RuntimeException())));
        String first = storage.saveBytes(JPEG, "point", "jpg").block();
        created.add(onDisk(first));
        assertThat(Files.exists(onDisk(first))).isTrue();
        String second = storage.saveBytes(JPEG, "point", "jpg").block();
        created.add(onDisk(second));
        assertThat(Files.exists(onDisk(second))).isTrue();
        // the second upload (and a read) did not call MinIO again
        verify(minio, times(1)).ensureBucketExists("pics");
        StepVerifier.create(storage.openPublic(first.substring(first.lastIndexOf('/') + 1)))
                .assertNext(f -> assertThat(f.contentType()).isEqualTo("image/jpeg")).verifyComplete();
        verify(minio, never()).exists(anyString(), anyString());
    }

    @Test
    @DisplayName("lecture : MinIO d'abord ; un fichier d'avant le changement (sur le disque) est servi quand MinIO ne l'a pas")
    void readsMinioThenDisk() throws Exception {
        minioUp();
        when(minio.exists("pics", "point_a.jpg")).thenReturn(Mono.just(true));
        when(minio.download("pics", "point_a.jpg")).thenReturn(Mono.just(JPEG));
        StepVerifier.create(storage.openPublic("point_a.jpg"))
                .assertNext(f -> {
                    assertThat(f.bytes()).isEqualTo(JPEG);
                    assertThat(f.contentType()).isEqualTo("image/jpeg");
                }).verifyComplete();

        String old = disk.saveBytes(JPEG, "point", "jpg").block();   // stored on disk before the switch
        created.add(onDisk(old));
        String name = old.substring(old.lastIndexOf('/') + 1);
        when(minio.exists("pics", name)).thenReturn(Mono.just(false));
        StepVerifier.create(storage.openPublic(name)).assertNext(f -> assertThat(f.bytes()).isEqualTo(JPEG)).verifyComplete();
        StepVerifier.create(storage.openPublic("point_missing.jpg")).verifyComplete();
    }

    @Test
    @DisplayName("une pièce d'identité n'est jamais lue par la route publique, ni un nom hors modèle")
    void documentsAreNeverPublic() {
        minioUp();
        StepVerifier.create(storage.openPublic("cni_recto_abc.pdf")).verifyComplete();
        StepVerifier.create(storage.openPublic("../../etc/passwd")).verifyComplete();
        verify(minio, never()).download(anyString(), anyString());
        when(minio.exists("docs", "cni_recto_abc.pdf")).thenReturn(Mono.just(true));
        when(minio.download("docs", "cni_recto_abc.pdf")).thenReturn(Mono.just(PDF));
        StepVerifier.create(storage.openPrivate("cni_recto_abc.pdf"))
                .assertNext(f -> assertThat(f.contentType()).isEqualTo("application/pdf")).verifyComplete();
    }

    @Test
    @DisplayName("la suppression retire le fichier du seau où il se trouve")
    void deleteRemovesFromTheBucketHoldingIt() {
        minioUp();
        when(minio.exists("pics", "point_a.jpg")).thenReturn(Mono.just(true));
        when(minio.exists("docs", "point_a.jpg")).thenReturn(Mono.just(false));
        when(minio.delete("pics", "point_a.jpg")).thenReturn(Mono.empty());
        StepVerifier.create(storage.deleteFile("uploads/images/point_a.jpg")).expectNext(true).verifyComplete();
        verify(minio).delete("pics", "point_a.jpg");
        verify(minio, never()).delete(eq("docs"), anyString());
        StepVerifier.create(storage.deleteFile("uploads/images/../x")).expectNext(false).verifyComplete();
    }
}
