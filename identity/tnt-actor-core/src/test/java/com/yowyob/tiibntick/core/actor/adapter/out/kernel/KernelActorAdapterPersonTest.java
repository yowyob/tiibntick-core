package com.yowyob.tiibntick.core.actor.adapter.out.kernel;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import java.time.Instant;
import java.util.UUID;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/** A person is read in the Kernel by the Kernel's own actor id, recorded when they connected (D-259, D-272). */
class KernelActorAdapterPersonTest {

    private MockWebServer kernel;
    private final UUID person = UUID.randomUUID(), kernelActor = UUID.randomUUID();
    private TntUser row;   // what the registry returns for `person`; null = unknown person

    private final ITntUserRepository registry = org.mockito.Mockito.mock(ITntUserRepository.class,
            invocation -> {
                if (invocation.getMethod().getName().equals("findById")) {
                    UUID id = invocation.getArgument(0);
                    return id.equals(person) && row != null ? Mono.just(row) : Mono.empty();
                }
                throw new UnsupportedOperationException(invocation.getMethod().getName());
            });

    @BeforeEach
    void start() throws Exception {
        kernel = new MockWebServer();
        kernel.start();
    }

    @AfterEach
    void stop() throws Exception {
        kernel.shutdown();
    }

    private KernelActorAdapter adapter() {
        WebClient client = WebClient.builder().baseUrl(kernel.url("/").toString()).build();
        KernelActorAdapter a = new KernelActorAdapter(client, client);
        a.setUsers(registry);
        return a;
    }

    private TntUser user(UUID linked) {
        Instant now = Instant.now();
        return new TntUser(person, now, UUID.randomUUID(), null, now, linked, AccountStatus.ACTIVE, null, now, null, null,
                "PENDING", null, null, null, null, null, 0);
    }

    private void kernelAnswers() {
        kernel.enqueue(new MockResponse().setHeader("Content-Type", "application/json")
                .setBody("{\"success\":true,\"data\":{\"id\":\"" + kernelActor + "\",\"name\":\"Jean Mballa\"}}"));
    }

    @Test
    void thePersonIsReadUnderTheKernelActorIdNotTheAccountId() throws Exception {
        row = user(kernelActor);
        kernelAnswers();

        StepVerifier.create(adapter().findById(person)).assertNext(dto -> assertThat(dto.id()).isEqualTo(kernelActor)).verifyComplete();

        RecordedRequest request = kernel.takeRequest();
        assertThat(request.getPath()).isEqualTo("/api/actors/" + kernelActor);
    }

    @Test
    void aPersonNeverConnectedSinceTheRegistryGivesNothingAndNoKernelCall() {
        row = user(null);

        StepVerifier.create(adapter().findById(person)).verifyComplete();

        assertThat(kernel.getRequestCount()).isZero();
    }

    @Test
    void anIdUnknownToTheRegistryIsPassedToTheKernelUnchanged() throws Exception {
        row = null;
        UUID legacy = UUID.randomUUID();
        kernelAnswers();

        StepVerifier.create(adapter().findById(legacy)).expectNextCount(1).verifyComplete();

        assertThat(kernel.takeRequest().getPath()).isEqualTo("/api/actors/" + legacy);
    }

    @Test
    void aPersonOfTheRegistryExistsWithoutAskingTheKernel() {
        row = user(null);

        StepVerifier.create(adapter().exists(person)).expectNext(true).verifyComplete();

        assertThat(kernel.getRequestCount()).isZero();
    }
}
