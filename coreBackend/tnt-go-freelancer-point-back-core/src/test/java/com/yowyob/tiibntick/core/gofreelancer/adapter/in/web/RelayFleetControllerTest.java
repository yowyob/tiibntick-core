package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.gofreelancer.TeamFixtures;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.FileStoragePort;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayFleetPhotoService;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayFleetService;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointAccessGuard;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.freelancer.FreelancerStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.relaypoint.RelayPointStatus;
import com.yowyob.tiibntick.core.resource.application.port.in.AgencyFleetUseCase;
import com.yowyob.tiibntick.core.resource.application.port.in.AssignVehicleCommand;
import com.yowyob.tiibntick.core.resource.application.port.in.CreateVehicleCommand;
import com.yowyob.tiibntick.core.resource.domain.exception.VehicleNotFoundException;
import com.yowyob.tiibntick.core.resource.domain.exception.VehicleStatusTransitionException;
import com.yowyob.tiibntick.core.resource.domain.model.Vehicle;
import com.yowyob.tiibntick.core.resource.domain.model.VehicleStatus;
import com.yowyob.tiibntick.core.resource.domain.model.VehicleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-228 — the owner of a relay point runs its own fleet; nobody else's vehicles are reachable through these routes. */
@DisplayName("My relay point — fleet")
class RelayFleetControllerTest {

    static final UUID TENANT = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID OWNER_USER = UUID.fromString("11111111-0000-0000-0000-000000000228");
    static final UUID OWNER_FREELANCER = UUID.fromString("22222222-0000-0000-0000-000000000228");
    static final UUID ORG = UUID.fromString("0a0a0a0a-0000-0000-0000-000000000228");
    static final UUID AGENCY = UUID.fromString("0b0b0b0b-0000-0000-0000-000000000228");
    static final UUID OTHER_AGENCY = UUID.fromString("0c0c0c0c-0000-0000-0000-000000000228");
    static final UUID DRIVER = UUID.fromString("0d0d0d0d-0000-0000-0000-000000000228");
    static final String BASE = "/api/v1/gofp/relay-point-profiles/mine/fleet";

    private final GofpRelayPointRepository relayPoints = mock(GofpRelayPointRepository.class);
    private final GofpFreelancerRepository freelancers = mock(GofpFreelancerRepository.class);
    private final GofpUserRepository users = mock(GofpUserRepository.class);
    private final AgencyFleetUseCase fleet = mock(AgencyFleetUseCase.class);
    private final FileStoragePort storage = mock(FileStoragePort.class);

    private final Vehicle mine = Vehicle.register(TENANT, ORG, AGENCY, "LT-123-AB", "Yamaha", "Crypton", 2022,
            VehicleType.MOTORCYCLE, 60, 0.3);
    private final Vehicle foreign = Vehicle.register(TENANT, ORG, OTHER_AGENCY, "XX-999-ZZ", "Toyota", "Hilux", 2020,
            VehicleType.CAR, 900, 3);

    private void relay(RelayPointStatus status, UUID agency, UUID org) {
        when(relayPoints.findAllByCoreFreelancerId(OWNER_FREELANCER)).thenAnswer(i -> Flux.just(GofpRelayPoint.builder()
                .id(UUID.randomUUID()).coreRelayPointId(UUID.randomUUID()).coreFreelancerId(OWNER_FREELANCER)
                .kernelAgencyId(agency).kernelOrganizationId(org).status(status).createdAt(Instant.now()).build()));
    }

    @BeforeEach
    void setUp() {
        when(freelancers.findByCoreUserId(any())).thenReturn(Mono.empty());
        when(freelancers.findByCoreUserId(OWNER_USER)).thenReturn(Mono.just(GofpFreelancer.builder()
                .id(OWNER_FREELANCER).coreFreelancerId(OWNER_FREELANCER).coreUserId(OWNER_USER).build()));
        when(relayPoints.findAllByCoreFreelancerId(any())).thenReturn(Flux.empty());
        when(fleet.listOfAgency(any(), any(), any())).thenReturn(Flux.empty());
        relay(RelayPointStatus.APPROVED, AGENCY, ORG);
        when(freelancers.findByCoreFreelancerId(DRIVER)).thenReturn(Mono.just(GofpFreelancer.builder()
                .id(DRIVER).coreFreelancerId(DRIVER).status(FreelancerStatus.APPROVED).isActive(true).build()));
    }

    private WebTestClient as(UUID userId) {
        TntSecurityContext ctx = TntSecurityContext.builder().userId(userId).tenantId(TENANT)
                .authenticated(true).roles(Set.of()).build();
        RelayFleetService service = new RelayFleetService(new RelayPointAccessGuard(relayPoints, freelancers, TeamFixtures.emptyTeam()), freelancers, users, fleet, TeamFixtures.noopTeamService());
        return WebTestClient.bindToController(new RelayFleetController(service, new RelayFleetPhotoService(service, storage, 1_000_000)))
                .controllerAdvice(new GlobalExceptionHandler())
                .argumentResolvers(cfg -> cfg.addCustomResolver(new RelayPointAccessControllerTest.FixedContextResolver(ctx)))
                .build();
    }

    @Test
    @DisplayName("lists only the vehicles of the relay's own agency")
    void listsOwnAgency() {
        when(fleet.listOfAgency(TENANT, AGENCY, null)).thenReturn(Flux.just(mine));
        as(OWNER_USER).get().uri(BASE + "/vehicles").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].registrationNumber").isEqualTo("LT-123-AB")
                .jsonPath("$[0].status").isEqualTo("AVAILABLE");
        verify(fleet).listOfAgency(TENANT, AGENCY, null);
    }

    @Test
    @DisplayName("registers a vehicle in the relay's agency, ignoring any organisation or agency sent in the body")
    void registerUsesTheRelayAgency() {
        when(fleet.registerInAgency(any())).thenReturn(Mono.just(mine));
        as(OWNER_USER).post().uri(BASE + "/vehicles").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"registrationNumber\":\"LT-123-AB\",\"brand\":\"Yamaha\",\"model\":\"Crypton\","
                        + "\"yearOfManufacture\":2022,\"type\":\"MOTORCYCLE\",\"maxWeightKg\":60,\"maxVolumeM3\":0.3,"
                        + "\"agencyId\":\"" + OTHER_AGENCY + "\",\"organizationId\":\"" + UUID.randomUUID() + "\"}")
                .exchange().expectStatus().isOk();
        ArgumentCaptor<CreateVehicleCommand> cmd = ArgumentCaptor.forClass(CreateVehicleCommand.class);
        verify(fleet).registerInAgency(cmd.capture());
        assertThat(cmd.getValue().agencyId()).isEqualTo(AGENCY);
        assertThat(cmd.getValue().organizationId()).isEqualTo(ORG);
        assertThat(cmd.getValue().tenantId()).isEqualTo(TENANT);
    }

    @Test
    @DisplayName("a caller without a relay point gets 404 NO_RELAY_POINT and nothing is read or written")
    void noRelayPoint() {
        as(UUID.randomUUID()).get().uri(BASE + "/vehicles").exchange().expectStatus().isNotFound();
        verify(fleet, never()).listOfAgency(any(), any(), any());
    }

    @Test
    @DisplayName("a point not approved yet, or without its Kernel agency, has no fleet: 409 RELAY_NOT_READY")
    void notReady() {
        relay(RelayPointStatus.PENDING, AGENCY, ORG);
        as(OWNER_USER).get().uri(BASE + "/vehicles").exchange().expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.code").isEqualTo("RELAY_NOT_READY");
        relay(RelayPointStatus.APPROVED, null, null);
        as(OWNER_USER).post().uri(BASE + "/vehicles").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"registrationNumber\":\"A\",\"brand\":\"B\",\"model\":\"C\",\"yearOfManufacture\":2020,"
                        + "\"type\":\"CAR\",\"maxWeightKg\":1,\"maxVolumeM3\":1}")
                .exchange().expectStatus().isEqualTo(409);
        verify(fleet, never()).registerInAgency(any());
    }

    @Test
    @DisplayName("every action is asked for the relay's own agency; a vehicle outside it is answered 404 VEHICLE_NOT_FOUND")
    void foreignVehicleIsInvisible() {
        UUID id = foreign.id();
        var notFound = new VehicleNotFoundException(id);
        when(fleet.assignInAgency(eq(AGENCY), any())).thenReturn(Mono.error(notFound));
        when(fleet.unassignInAgency(TENANT, AGENCY, id)).thenReturn(Mono.error(notFound));
        when(fleet.sendToMaintenanceInAgency(eq(AGENCY), any())).thenReturn(Mono.error(notFound));
        when(fleet.completeMaintenanceInAgency(eq(TENANT), eq(AGENCY), eq(id), any())).thenReturn(Mono.error(notFound));
        when(fleet.retireInAgency(TENANT, AGENCY, id)).thenReturn(Mono.error(notFound));
        for (String action : new String[] {"/driver/release", "/retire", "/maintenance/complete"}) {
            as(OWNER_USER).post().uri(BASE + "/vehicles/" + id + action).exchange()
                    .expectStatus().isNotFound().expectBody().jsonPath("$.code").isEqualTo("VEHICLE_NOT_FOUND");
        }
        as(OWNER_USER).post().uri(BASE + "/vehicles/" + id + "/driver").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"driverId\":\"" + DRIVER + "\"}").exchange().expectStatus().isNotFound();
        as(OWNER_USER).post().uri(BASE + "/vehicles/" + id + "/maintenance").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"maintenanceType\":\"PREVENTIVE\",\"reason\":\"x\"}").exchange().expectStatus().isNotFound();
        verify(fleet).unassignInAgency(TENANT, AGENCY, id);
        verify(fleet).retireInAgency(TENANT, AGENCY, id);
    }

    @Test
    @DisplayName("puts an approved, active courier at the wheel of an own vehicle")
    void assignDriver() {
        when(fleet.assignInAgency(eq(AGENCY), any())).thenReturn(Mono.just(mine.assign(DRIVER)));
        as(OWNER_USER).post().uri(BASE + "/vehicles/" + mine.id() + "/driver").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"driverId\":\"" + DRIVER + "\"}").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("ASSIGNED")
                .jsonPath("$.assignedDelivererId").isEqualTo(DRIVER.toString());
        ArgumentCaptor<AssignVehicleCommand> cmd = ArgumentCaptor.forClass(AssignVehicleCommand.class);
        verify(fleet).assignInAgency(eq(AGENCY), cmd.capture());
        assertThat(cmd.getValue().delivererId()).isEqualTo(DRIVER);
        assertThat(cmd.getValue().vehicleId()).isEqualTo(mine.id());
    }

    @Test
    @DisplayName("an unknown, unapproved, inactive or paused courier is refused: 422 DRIVER_NOT_ELIGIBLE")
    void driverNotEligible() {
        UUID pending = UUID.randomUUID();
        when(freelancers.findByCoreFreelancerId(pending)).thenReturn(Mono.just(GofpFreelancer.builder()
                .id(pending).coreFreelancerId(pending).status(FreelancerStatus.PENDING).isActive(true).build()));
        UUID inactive = UUID.randomUUID();
        when(freelancers.findByCoreFreelancerId(inactive)).thenReturn(Mono.just(GofpFreelancer.builder()
                .id(inactive).coreFreelancerId(inactive).status(FreelancerStatus.APPROVED).isActive(false).build()));
        UUID paused = UUID.randomUUID();   // D-420: approved and active, but paused their availability
        when(freelancers.findByCoreFreelancerId(paused)).thenReturn(Mono.just(GofpFreelancer.builder()
                .id(paused).coreFreelancerId(paused).status(FreelancerStatus.APPROVED).isActive(true)
                .availabilityStatus(GofpFreelancer.AVAILABILITY_PAUSED).build()));
        when(freelancers.findByCoreFreelancerId(eq(UUID.fromString("00000000-0000-0000-0000-0000000000aa"))))
                .thenReturn(Mono.empty());
        for (String id : new String[] {pending.toString(), inactive.toString(), paused.toString(),
                "00000000-0000-0000-0000-0000000000aa"}) {
            as(OWNER_USER).post().uri(BASE + "/vehicles/" + mine.id() + "/driver").contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"driverId\":\"" + id + "\"}").exchange().expectStatus().isEqualTo(422)
                    .expectBody().jsonPath("$.code").isEqualTo("DRIVER_NOT_ELIGIBLE");
        }
        as(OWNER_USER).post().uri(BASE + "/vehicles/" + mine.id() + "/driver").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{}").exchange().expectStatus().isEqualTo(422);
        verify(fleet, never()).assignInAgency(any(), any());
    }

    @Test
    @DisplayName("a state the vehicle cannot leave (already assigned, retired…) is answered 409 VEHICLE_STATE")
    void stateRefused() {
        when(fleet.retireInAgency(TENANT, AGENCY, mine.id()))
                .thenReturn(Mono.error(new VehicleStatusTransitionException(mine.id(), VehicleStatus.ASSIGNED, VehicleStatus.RETIRED)));
        as(OWNER_USER).post().uri(BASE + "/vehicles/" + mine.id() + "/retire").exchange()
                .expectStatus().isEqualTo(409).expectBody().jsonPath("$.code").isEqualTo("VEHICLE_STATE");
    }

    @Test
    @DisplayName("sends an own vehicle to maintenance, and back, with the reason and the type chosen by the owner")
    void maintenanceRoundTrip() {
        when(fleet.sendToMaintenanceInAgency(eq(AGENCY), any())).thenReturn(Mono.just(mine));
        when(fleet.completeMaintenanceInAgency(eq(TENANT), eq(AGENCY), eq(mine.id()), any())).thenReturn(Mono.just(mine));
        as(OWNER_USER).post().uri(BASE + "/vehicles/" + mine.id() + "/maintenance").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"maintenanceType\":\"CORRECTIVE\",\"reason\":\"Pneu crevé\"}").exchange().expectStatus().isOk();
        as(OWNER_USER).post().uri(BASE + "/vehicles/" + mine.id() + "/maintenance/complete").exchange().expectStatus().isOk();
        verify(fleet).sendToMaintenanceInAgency(eq(AGENCY), any());
        verify(fleet).completeMaintenanceInAgency(eq(TENANT), eq(AGENCY), eq(mine.id()), any());
    }

    @Test
    @DisplayName("finds drivers by name among approved, active couriers, never returning contact details")
    void driverCandidates() {
        UUID cu = UUID.randomUUID();
        UUID cf = UUID.randomUUID();
        when(freelancers.findAllByStatusAndIsActive(FreelancerStatus.APPROVED, true)).thenReturn(Flux.just(
                GofpFreelancer.builder().id(cf).coreFreelancerId(cf).coreUserId(cu).status(FreelancerStatus.APPROVED)
                        .isActive(true).rating(4.5).totalDeliveries(12).availabilityStatus("AVAILABLE").build()));
        when(users.findByCoreUserId(cu)).thenReturn(Mono.just(GofpUser.builder().coreUserId(cu).firstName("Awa")
                .lastName("Mballa").phone("+237600000000").email("awa@example.org").build()));
        as(OWNER_USER).get().uri(BASE + "/drivers?q=mba").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].id").isEqualTo(cf.toString())
                .jsonPath("$[0].lastName").isEqualTo("Mballa")
                .jsonPath("$[0].phone").doesNotExist().jsonPath("$[0].email").doesNotExist();
        as(OWNER_USER).get().uri(BASE + "/drivers?q=zzz").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(0);
        as(OWNER_USER).get().uri(BASE + "/drivers?q=a").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(0);
    }

    @Test
    @DisplayName("lists the names of the couriers who drive the fleet today, from the agency's assigned vehicles only")
    void fleetDriversAreThoseOfTheAssignedVehicles() {
        UUID cu = UUID.randomUUID();
        UUID cf = UUID.randomUUID();
        Vehicle driven = mine.assign(cf);
        when(fleet.listOfAgency(TENANT, AGENCY, com.yowyob.tiibntick.core.resource.domain.model.VehicleStatus.ASSIGNED))
                .thenReturn(Flux.just(driven, driven));
        when(freelancers.findByCoreFreelancerId(cf)).thenReturn(Mono.just(GofpFreelancer.builder().id(cf)
                .coreFreelancerId(cf).coreUserId(cu).status(FreelancerStatus.SUSPENDED).isActive(false).build()));
        when(users.findByCoreUserId(cu)).thenReturn(Mono.just(GofpUser.builder().coreUserId(cu).firstName("Awa")
                .lastName("Mballa").phone("+237600000000").build()));
        as(OWNER_USER).get().uri(BASE + "/drivers?assigned=true").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(1).jsonPath("$[0].id").isEqualTo(cf.toString())
                .jsonPath("$[0].firstName").isEqualTo("Awa").jsonPath("$[0].phone").doesNotExist();
    }

    // ── D-406: pictures of the vehicles ───────────────────────────────────────

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00, 0x01};

    private static org.springframework.util.MultiValueMap<String, org.springframework.http.HttpEntity<?>> file(byte[] bytes, String name, MediaType type) {
        MultipartBodyBuilder body = new MultipartBodyBuilder();
        body.part("file", new ByteArrayResource(bytes) {
            @Override public String getFilename() { return name; }
        }).contentType(type);
        return body.build();
    }

    private WebTestClient.ResponseSpec upload(WebTestClient client, UUID vehicle, byte[] bytes, String name, MediaType type) {
        return client.post().uri(BASE + "/vehicles/{id}/photos", vehicle)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData(file(bytes, name, type))).exchange();
    }

    @Test
    @DisplayName("a picture is added to a vehicle of the point (stored, then listed on the vehicle); a 7th is refused and nothing is stored")
    void addsPicturesUpToSix() {
        when(fleet.listOfAgency(TENANT, AGENCY, null)).thenReturn(Flux.just(mine));
        when(storage.saveBytes(any(), eq("vehicule"), eq("jpg"))).thenReturn(Mono.just("uploads/images/vehicule_1.jpg"));
        when(fleet.replacePhotosInAgency(eq(TENANT), eq(AGENCY), eq(mine.id()), any()))
                .thenAnswer(i -> Mono.just(mine.replacePhotos(i.getArgument(3))));

        upload(as(OWNER_USER), mine.id(), JPEG, "a.jpg", MediaType.IMAGE_JPEG).expectStatus().isOk()
                .expectBody().jsonPath("$.photoUrls[0]").isEqualTo("uploads/images/vehicule_1.jpg");

        // a vehicle already holding six pictures
        Vehicle full = mine.replacePhotos(java.util.stream.IntStream.range(0, 6).mapToObj(i -> "uploads/images/v" + i + ".jpg").toList());
        when(fleet.listOfAgency(TENANT, AGENCY, null)).thenReturn(Flux.just(full));
        org.mockito.Mockito.clearInvocations(storage);
        upload(as(OWNER_USER), mine.id(), JPEG, "b.jpg", MediaType.IMAGE_JPEG).expectStatus().isBadRequest();
        verify(storage, never()).saveBytes(any(), any(), any());
    }

    @Test
    @DisplayName("not an image: 415 and nothing stored; a vehicle of another point or an unknown one: 404")
    void refusesFilesAndForeignVehicles() {
        when(fleet.listOfAgency(TENANT, AGENCY, null)).thenReturn(Flux.just(mine));
        upload(as(OWNER_USER), mine.id(), "%PDF-1.4".getBytes(), "x.pdf", MediaType.APPLICATION_PDF).expectStatus().isEqualTo(415);
        verify(storage, never()).saveBytes(any(), any(), any());
        upload(as(OWNER_USER), foreign.id(), JPEG, "a.jpg", MediaType.IMAGE_JPEG).expectStatus().isNotFound();
        verify(fleet, never()).replacePhotosInAgency(any(), any(), any(), any());
    }

    @Test
    @DisplayName("a stranger (no relay point) cannot add or remove a picture")
    void strangerCannotTouchPictures() {
        when(relayPoints.findAllByCoreFreelancerId(any())).thenReturn(Flux.empty());
        upload(as(UUID.randomUUID()), mine.id(), JPEG, "a.jpg", MediaType.IMAGE_JPEG).expectStatus().is4xxClientError();
        as(UUID.randomUUID()).delete().uri(BASE + "/vehicles/{id}/photos/vehicule_1.jpg", mine.id()).exchange().expectStatus().is4xxClientError();
        verify(fleet, never()).replacePhotosInAgency(any(), any(), any(), any());
        verify(storage, never()).deleteFile(any());
    }

    @Test
    @DisplayName("a picture is removed by its file name and its file deleted; an unknown name is 404")
    void removesAPicture() {
        Vehicle pictured = mine.replacePhotos(java.util.List.of("uploads/images/vehicule_1.jpg", "uploads/images/vehicule_2.png"));
        when(fleet.listOfAgency(TENANT, AGENCY, null)).thenReturn(Flux.just(pictured));
        when(fleet.replacePhotosInAgency(eq(TENANT), eq(AGENCY), eq(mine.id()), any()))
                .thenAnswer(i -> Mono.just(mine.replacePhotos(i.getArgument(3))));
        when(storage.deleteFile("uploads/images/vehicule_1.jpg")).thenReturn(Mono.just(true));

        as(OWNER_USER).delete().uri(BASE + "/vehicles/{id}/photos/vehicule_1.jpg", mine.id()).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.photoUrls.length()").isEqualTo(1).jsonPath("$.photoUrls[0]").isEqualTo("uploads/images/vehicule_2.png");
        verify(storage).deleteFile("uploads/images/vehicule_1.jpg");

        as(OWNER_USER).delete().uri(BASE + "/vehicles/{id}/photos/inconnue.jpg", mine.id()).exchange().expectStatus().isNotFound();
    }
}
