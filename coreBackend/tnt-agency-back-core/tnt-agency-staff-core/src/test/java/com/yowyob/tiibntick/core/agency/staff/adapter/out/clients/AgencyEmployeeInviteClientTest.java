package com.yowyob.tiibntick.core.agency.staff.adapter.out.clients;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpServer;
import com.yowyob.tiibntick.common.exception.TntException;
import com.yowyob.tiibntick.core.agency.staff.application.port.out.AgencyEmployeeInvitePort.InviteCommand;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Kernel employee invitation")
class AgencyEmployeeInviteClientTest {

    private final UUID tenantId = UUID.randomUUID();
    private final UUID orgId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final UUID actorId = UUID.randomUUID();
    private final AtomicInteger calls = new AtomicInteger();

    private HttpServer server;
    private AgencyEmployeeInviteClient client;
    private volatile int inviteStatus = 201;
    private volatile String inviteResponse;
    private volatile String listResponse = "{\"data\":[]}";
    private volatile Headers headers;
    private volatile String query;
    private volatile JsonNode body;
    private volatile UUID acceptedSite;
    private final List<String> invitedSites = new CopyOnWriteArrayList<>();

    @BeforeEach
    void start() throws IOException {
        inviteResponse = "{\"success\":true,\"data\":" + member("PENDING") + "}";
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/kernel-api/api/employees", exchange -> {
            calls.incrementAndGet();
            boolean invite = exchange.getRequestURI().getPath().endsWith("/invite");
            int status = invite ? inviteStatus : 200;
            String response = invite ? inviteResponse : listResponse;
            if (invite) {
                headers = exchange.getRequestHeaders();
                query = exchange.getRequestURI().getQuery();
                body = new ObjectMapper().readTree(exchange.getRequestBody());
                String site = body.path("agencyId").asText("");
                invitedSites.add(site);
                if (acceptedSite != null && acceptedSite.toString().equals(site)) {
                    status = 201;
                    response = "{\"success\":true,\"data\":" + member("PENDING") + "}";
                }
            }
            byte[] out = response.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, out.length);
            exchange.getResponseBody().write(out);
            exchange.close();
        });
        server.start();
        client = new AgencyEmployeeInviteClient(WebClient.builder()
                .baseUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/kernel-api")
                .build());
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private String member(String status) {
        return "{\"userId\":\"" + userId + "\",\"actorId\":\"" + actorId
                + "\",\"email\":\"awa@example.com\",\"status\":\"" + status + "\"}";
    }

    private InviteCommand command(UUID kernelAgencyId) {
        return new InviteCommand(tenantId, orgId, kernelAgencyId, "Awa", "Ndongo", "awa@example.com", "livreur");
    }

    private void refuse(int status, String code) {
        inviteStatus = status;
        inviteResponse = "{\"success\":false,\"message\":\"refused\",\"errorCode\":\"" + code + "\"}";
    }

    @Test
    void sendsTheOrganizationContextAndNoPassword() {
        UUID site = UUID.randomUUID();
        StepVerifier.create(client.invite(command(site)))
                .assertNext(invited -> {
                    assertThat(invited.userId()).isEqualTo(userId);
                    assertThat(invited.actorId()).isEqualTo(actorId);
                })
                .verifyComplete();

        assertThat(headers.getFirst("X-Organization-Id")).isEqualTo(orgId.toString());
        assertThat(headers.getFirst("X-Tenant-Id")).isEqualTo(tenantId.toString());
        assertThat(query).isEqualTo("organizationId=" + orgId);
        assertThat(body.path("agencyId").asText()).isEqualTo(site.toString());
        assertThat(body.has("password")).isFalse();
    }

    @Test
    void omitsTheAgencyWhenThereIsNoKernelSite() {
        StepVerifier.create(client.invite(command(null))).expectNextCount(1).verifyComplete();
        assertThat(body.has("agencyId")).isFalse();
    }

    @Test
    void explainsThatHrmIsNotSubscribed() {
        refuse(403, "ORGANIZATION_SERVICE_NOT_SUBSCRIBED");
        StepVerifier.create(client.invite(command(null)))
                .expectErrorSatisfies(e -> assertThat(((TntException) e).getErrorCode())
                        .isEqualTo("KERNEL_HRM_NOT_SUBSCRIBED"))
                .verify();
    }

    @Test
    void explainsAPlainForbidden() {
        refuse(403, "ACCESS_DENIED");
        StepVerifier.create(client.invite(command(null)))
                .expectErrorSatisfies(e -> assertThat(((TntException) e).getErrorCode())
                        .isEqualTo("KERNEL_INVITE_FORBIDDEN"))
                .verify();
    }

    @Test
    void linksAnAlreadyActiveMember() {
        refuse(409, "EMPLOYEE_MEMBERSHIP_DUPLICATE");
        listResponse = "{\"data\":[" + member("ACTIVE") + "]}";
        StepVerifier.create(client.invite(command(null)))
                .assertNext(invited -> assertThat(invited.userId()).isEqualTo(userId))
                .verifyComplete();
    }

    private static String otherMember(UUID site, String matricule) {
        return "{\"userId\":\"" + UUID.randomUUID() + "\",\"email\":\"other@example.com\",\"status\":\"ACTIVE\","
                + "\"agencyId\":\"" + site + "\",\"matricule\":\"" + matricule + "\"}";
    }

    @Test
    void linksAnActiveMemberFoundByUserId() {
        inviteStatus = 409;
        inviteResponse = "{\"success\":false,\"errorCode\":\"EMPLOYEE_MEMBERSHIP_DUPLICATE\",\"message\":\"User "
                + userId + " is already an employee of organization " + orgId + ".\"}";
        listResponse = "{\"data\":[" + member("ACTIVE").replace("awa@example.com", "awa@yowyob.com") + "]}";
        StepVerifier.create(client.invite(command(null)))
                .assertNext(invited -> assertThat(invited.userId()).isEqualTo(userId))
                .verifyComplete();
        assertThat(invitedSites).hasSize(1);
    }

    @Test
    void retriesOnTheSiteOfTheLatestMatricule() {
        UUID older = UUID.randomUUID();
        UUID latest = UUID.randomUUID();
        refuse(409, "EMPLOYEE_MEMBERSHIP_DUPLICATE");
        acceptedSite = latest;
        listResponse = "{\"data\":[" + otherMember(older, "EMP000001") + "," + otherMember(latest, "EMP000002") + "]}";
        StepVerifier.create(client.invite(command(null)))
                .assertNext(invited -> assertThat(invited.userId()).isEqualTo(userId))
                .verifyComplete();
        assertThat(invitedSites).containsExactly("", latest.toString());
    }

    @Test
    void reportsAMatriculeConflictWhenNoSiteWorks() {
        UUID site = UUID.randomUUID();
        refuse(409, "EMPLOYEE_MEMBERSHIP_DUPLICATE");
        listResponse = "{\"data\":[" + otherMember(site, "EMP000001") + "]}";
        StepVerifier.create(client.invite(command(null)))
                .expectErrorSatisfies(e -> assertThat(((TntException) e).getErrorCode())
                        .isEqualTo("KERNEL_MATRICULE_CONFLICT"))
                .verify();
        assertThat(invitedSites).containsExactly("", site.toString());
    }

    @Test
    void refusesASessionOpenedOnAnotherOrganization() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none")
                .subject(UUID.randomUUID().toString())
                .claim("tid", tenantId.toString())
                .claim("oid", UUID.randomUUID().toString())
                .build();
        StepVerifier.create(client.invite(command(null))
                        .contextWrite(ReactiveSecurityContextHolder.withAuthentication(
                                new JwtAuthenticationToken(jwt, List.of()))))
                .expectErrorSatisfies(e -> assertThat(((TntException) e).getErrorCode())
                        .isEqualTo("KERNEL_SESSION_ORGANIZATION_MISMATCH"))
                .verify();
        assertThat(calls).hasValue(0);
    }
}
