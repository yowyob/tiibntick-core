package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.ContactDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.ContactUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.GofpClientUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.GofpFreelancerUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.GofpUserUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.service.CourierPresenceService;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpClient;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Audit 2026-12-25, family F1 (GOFPM-001/002/003): the older Go routes answered to any signed-in account. Each route
 * is now reserved to {@code gofp-admin} or limited to the caller's own rows; this test proves both halves.
 */
@DisplayName("F1 — routes Go héritées : fonction et objet")
class LegacyRoutesAccessTest {

    private static final UUID ME = UUID.fromString("11111111-0000-0000-0000-00000000f101");
    private static final UUID OTHER = UUID.fromString("22222222-0000-0000-0000-00000000f101");

    private static TntSecurityContext ctx(UUID user, String... permissions) {
        return TntSecurityContext.builder().userId(user).tenantId(UUID.randomUUID()).authenticated(true)
                .permissions(Set.of(permissions)).build();
    }

    private static WebTestClient client(Object controller, TntSecurityContext ctx) {
        return WebTestClient.bindToController(controller)
                .controllerAdvice(new GlobalExceptionHandler())
                .argumentResolvers(cfg -> cfg.addCustomResolver(new RelayPointAccessControllerTest.FixedContextResolver(ctx)))
                .build();
    }

    // ── function level: every route is annotated, except the documented self-or-admin reads ───────────────

    private static boolean isRoute(Method m) {
        return m.isAnnotationPresent(GetMapping.class) || m.isAnnotationPresent(PostMapping.class)
                || m.isAnnotationPresent(PutMapping.class) || m.isAnnotationPresent(PatchMapping.class)
                || m.isAnnotationPresent(DeleteMapping.class);
    }

    private static void assertGuarded(Class<?> controller, Set<String> selfOrAdminReads) {
        for (Method m : controller.getDeclaredMethods()) {
            if (!isRoute(m)) continue;
            boolean guarded = m.isAnnotationPresent(RequirePermission.class);
            if (selfOrAdminReads.contains(m.getName())) {
                assertThat(guarded).as("%s#%s checks the object, not a permission", controller.getSimpleName(), m.getName()).isFalse();
            } else {
                assertThat(guarded).as("%s#%s must carry @RequirePermission", controller.getSimpleName(), m.getName()).isTrue();
                assertThat(m.getAnnotation(RequirePermission.class).resource()).isEqualTo("gofp-admin");
            }
        }
    }

    @Test
    @DisplayName("GofpUserController, GofpClientController, GofpFreelancerProfileController : aucune route sans garde")
    void everyLegacyRouteIsGuarded() {
        assertGuarded(GofpUserController.class, Set.of("getByCoreUserId"));
        assertGuarded(GofpClientController.class, Set.of("getByCoreUserId"));
        // the courier's own writes keep their own checks (token, /me routes)
        assertGuarded(GofpFreelancerProfileController.class, Set.of("updateMyLocation", "myAvailability",
                "setMyAvailability", "createOrUpdate", "getById", "getByCoreFreelancerId", "getByCoreUserId",
                "updateLocation"));
    }

    // ── object level ──────────────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("GofpUser : on lit sa propre ligne, jamais celle d'un autre ; l'administrateur lit toutes")
    void userRowIsReadBySelfOrAdminOnly() {
        GofpUserUseCase useCase = mock(GofpUserUseCase.class);
        when(useCase.findByCoreUserId(any())).thenAnswer(inv -> Mono.just(GofpUser.builder().coreUserId(inv.getArgument(0)).build()));
        var asMe = client(new GofpUserController(useCase), ctx(ME));
        asMe.get().uri("/api/v1/gofp/users/by-core-user/" + ME).exchange().expectStatus().isOk();
        asMe.get().uri("/api/v1/gofp/users/by-core-user/" + OTHER).exchange().expectStatus().isForbidden();
        verify(useCase, never()).findByCoreUserId(OTHER);
        client(new GofpUserController(useCase), ctx(OTHER, "gofp-admin:manage"))
                .get().uri("/api/v1/gofp/users/by-core-user/" + ME).exchange().expectStatus().isOk();
    }

    @Test
    @DisplayName("GofpClient : même règle")
    void clientRowIsReadBySelfOrAdminOnly() {
        GofpClientUseCase useCase = mock(GofpClientUseCase.class);
        when(useCase.findByCoreUserId(any())).thenAnswer(inv -> Mono.just(GofpClient.builder().coreUserId(inv.getArgument(0)).build()));
        var asMe = client(new GofpClientController(useCase), ctx(ME));
        asMe.get().uri("/api/v1/gofp/clients/by-core-user/" + ME).exchange().expectStatus().isOk();
        asMe.get().uri("/api/v1/gofp/clients/by-core-user/" + OTHER).exchange().expectStatus().isForbidden();
    }

    @Test
    @DisplayName("profil livreur : le corps ne choisit jamais la ligne ; l'id d'un autre livreur est refusé")
    void courierProfileIsTheCallersOwn() {
        GofpFreelancerUseCase useCase = mock(GofpFreelancerUseCase.class);
        UUID victimProfile = UUID.randomUUID();
        when(useCase.createOrUpdateOwn(any(), any())).thenAnswer(inv -> {
            UUID caller = inv.getArgument(1);
            GofpFreelancer body = inv.getArgument(0);
            return victimProfile.equals(body.getCoreFreelancerId())
                    ? Mono.<GofpFreelancer>error(new org.springframework.security.access.AccessDeniedException("someone else's"))
                    : Mono.just(GofpFreelancer.builder().coreUserId(caller).coreFreelancerId(body.getCoreFreelancerId()).build());
        });
        var controller = new GofpFreelancerProfileController(useCase, mock(CourierPresenceService.class));
        TntSecurityContext me = ctx(ME);

        // called directly: the JSON mapper of the test slice rejects primitives the real mapper accepts
        GofpFreelancer stolen = GofpFreelancer.builder().coreFreelancerId(victimProfile).remainingDeliveries(99999).build();
        org.junit.jupiter.api.Assertions.assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> controller.createOrUpdate(stolen, me).block());

        GofpFreelancer own = GofpFreelancer.builder().coreFreelancerId(UUID.randomUUID()).remainingDeliveries(99999).build();
        assertThat(controller.createOrUpdate(own, me).block().getStatusCode().value()).isEqualTo(201);
        // the use case always receives the caller's account from the token
        verify(useCase, org.mockito.Mockito.times(2)).createOrUpdateOwn(any(), org.mockito.ArgumentMatchers.eq(ME));
    }

    @Test
    @DisplayName("profil livreur : lecture par id réservée au livreur lui-même et à l'administrateur")
    void courierProfileReadIsSelfOrAdmin() {
        GofpFreelancerUseCase useCase = mock(GofpFreelancerUseCase.class);
        UUID profile = UUID.randomUUID();
        when(useCase.findById(profile)).thenReturn(Mono.just(GofpFreelancer.builder().id(profile).coreUserId(ME).build()));
        var presence = mock(CourierPresenceService.class);
        client(new GofpFreelancerProfileController(useCase, presence), ctx(ME))
                .get().uri("/api/v1/gofp/freelancer-profiles/" + profile).exchange().expectStatus().isOk();
        client(new GofpFreelancerProfileController(useCase, presence), ctx(OTHER))
                .get().uri("/api/v1/gofp/freelancer-profiles/" + profile).exchange().expectStatus().isForbidden();
        client(new GofpFreelancerProfileController(useCase, presence), ctx(OTHER, "gofp-admin:manage"))
                .get().uri("/api/v1/gofp/freelancer-profiles/" + profile).exchange().expectStatus().isOk();
    }

    @Test
    @DisplayName("contacts : le carnet d'un autre est inaccessible, le propriétaire du corps est ignoré")
    void contactBookIsTheCallersOwn() {
        ContactUseCase useCase = mock(ContactUseCase.class);
        ContactDTO theirs = new ContactDTO();
        UUID contactId = UUID.randomUUID();
        theirs.setId(contactId);
        theirs.setUserId(OTHER);
        when(useCase.getContactById(contactId)).thenReturn(Mono.just(theirs));
        when(useCase.getContactsByUserId(any())).thenReturn(Flux.empty());
        when(useCase.createContact(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        var c = client(new ContactController(useCase), ctx(ME));

        c.get().uri("/api/v1/contacts/user/" + OTHER).exchange().expectStatus().isForbidden();
        c.get().uri("/api/v1/contacts/user/" + ME).exchange().expectStatus().isOk();
        c.get().uri("/api/v1/contacts/" + contactId).exchange().expectStatus().isForbidden();
        c.delete().uri("/api/v1/contacts/" + contactId).exchange().expectStatus().isForbidden();
        c.put().uri("/api/v1/contacts/" + contactId).header("Content-Type", "application/json")
                .bodyValue("{\"firstName\":\"x\"}").exchange().expectStatus().isForbidden();
        verify(useCase, never()).deleteContact(any());
        verify(useCase, never()).updateContact(any(), any());

        // a contact created for somebody else lands in the caller's own book
        c.post().uri("/api/v1/contacts").header("Content-Type", "application/json")
                .bodyValue("{\"userId\":\"" + OTHER + "\",\"firstName\":\"Awa\"}").exchange().expectStatus().isCreated();
        org.mockito.ArgumentCaptor<ContactDTO> saved = org.mockito.ArgumentCaptor.forClass(ContactDTO.class);
        verify(useCase).createContact(saved.capture());
        assertThat(saved.getValue().getUserId()).isEqualTo(ME);
        assertThat(List.of(ME)).contains(saved.getValue().getUserId());
    }

    @Test
    @DisplayName("GOFPM-009 : les anciennes routes /api/clients et /api/users répondent 410 au lieu d'un faux succès")
    void retiredFirstGenerationRoutesAnswerGone() {
        var clients = client(new ClientController(), ctx(ME));
        clients.post().uri("/api/clients").header("Content-Type", "application/json").bodyValue("{}").exchange()
                .expectStatus().isEqualTo(410);
        clients.patch().uri("/api/clients/" + UUID.randomUUID() + "/profile-photo").exchange().expectStatus().isEqualTo(410);
        clients.get().uri("/api/clients/check-email?email=a@b.c").exchange().expectStatus().isEqualTo(410);
        var users = client(new UserController(), ctx(ME));
        users.post().uri("/api/users/register").header("Content-Type", "application/json").bodyValue("{}").exchange()
                .expectStatus().isEqualTo(410);
        users.get().uri("/api/users").exchange().expectStatus().isEqualTo(410);
    }
}
