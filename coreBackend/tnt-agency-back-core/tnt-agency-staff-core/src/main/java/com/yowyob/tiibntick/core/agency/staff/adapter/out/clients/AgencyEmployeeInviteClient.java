package com.yowyob.tiibntick.core.agency.staff.adapter.out.clients;

import com.fasterxml.jackson.databind.JsonNode;
import com.yowyob.tiibntick.common.logging.LogMasking;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.exception.TntConflictException;
import com.yowyob.tiibntick.common.exception.TntException;
import com.yowyob.tiibntick.common.exception.TntUnauthorizedException;
import com.yowyob.tiibntick.common.exception.TntValidationException;
import com.yowyob.tiibntick.core.agency.staff.application.port.out.AgencyEmployeeInvitePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Invites an employee directly on the Kernel ({@code POST /api/employees/invite}) with the caller's Bearer.
 *
 * <p>The Kernel grants the owner's rights only in the organization of the request context, taken from the token's
 * {@code oid} or from {@code X-Organization-Id}. The {@code organizationId} query parameter does not set it.
 */
@Component
public class AgencyEmployeeInviteClient implements AgencyEmployeeInvitePort {

    private static final Logger log = LoggerFactory.getLogger(AgencyEmployeeInviteClient.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String FAILED = "STAFF_ACCOUNT_PROVISION_FAILED";
    private static final String DUPLICATE = "EMPLOYEE_MEMBERSHIP_DUPLICATE";
    private static final int MAX_SITE_RETRIES = 3;
    private static final Pattern TRAILING_NUMBER = Pattern.compile("(\\d{1,18})\\D*$");
    private static final Pattern CONFLICTING_USER =
            Pattern.compile("User ([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}) ");

    private final WebClient kernelUserWebClient;

    public AgencyEmployeeInviteClient(@Qualifier("kernelUserWebClient") WebClient kernelUserWebClient) {
        this.kernelUserWebClient = kernelUserWebClient;
    }

    @Override
    public Mono<InvitedEmployee> invite(InviteCommand command) {
        return checkSessionContext(command)
                .then(Mono.defer(() -> sendInvite(command, command.kernelAgencyId())))
                .onErrorResume(WebClientResponseException.Conflict.class, e -> resolveConflict(command, e))
                .doOnSuccess(invited -> log.info(
                        "[AgencyInvite] Employee invited tenantId={} orgId={} userId={}",
                        command.tenantId(), command.kernelOrganizationId(), invited.userId()))
                .onErrorMap(e -> !(e instanceof TntException), e -> mapError(command, e));
    }

    private Mono<InvitedEmployee> sendInvite(InviteCommand command, UUID kernelAgencyId) {
        Map<String, Object> body = new HashMap<>();
        body.put("firstName", command.firstName());
        body.put("lastName", command.lastName());
        body.put("email", command.email());
        if (kernelAgencyId != null) {
            body.put("agencyId", kernelAgencyId);
        }
        if (command.jobTitle() != null && !command.jobTitle().isBlank()) {
            body.put("jobTitle", command.jobTitle());
        }
        return kernelUserWebClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/employees/invite")
                        .queryParam("organizationId", command.kernelOrganizationId())
                        .build())
                .headers(headers -> contextHeaders(headers, command))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(String.class)
                .map(AgencyEmployeeInviteClient::readJson)
                .switchIfEmpty(Mono.error(new TntValidationException(FAILED,
                        "Le Kernel n'a renvoyé aucun compte pour " + command.email() + ".", null)))
                .map(envelope -> parseInvitedEmployee(envelope.has("data") ? envelope.get("data") : envelope));
    }

    /** A header that contradicts the token is refused by the Kernel with an opaque 401. */
    private Mono<Void> checkSessionContext(InviteCommand command) {
        return ReactiveSecurityContextHolder.getContext()
                .mapNotNull(ctx -> ctx.getAuthentication() instanceof JwtAuthenticationToken jwt ? jwt.getToken() : null)
                .flatMap(jwt -> {
                    if (differs(jwt, "oid", command.kernelOrganizationId())) {
                        return Mono.<Void>error(new TntValidationException("KERNEL_SESSION_ORGANIZATION_MISMATCH",
                                "Votre session est ouverte sur une autre organisation Yowyob. "
                                        + "Reconnectez-vous en choisissant l'organisation de cette agence.", null));
                    }
                    if (differs(jwt, "tid", command.tenantId())) {
                        return Mono.<Void>error(new TntValidationException("KERNEL_SESSION_TENANT_MISMATCH",
                                "Votre session est ouverte sur un autre espace Yowyob. "
                                        + "Reconnectez-vous avec le compte de cette agence.", null));
                    }
                    return Mono.<Void>empty();
                });
    }

    private static boolean differs(Jwt jwt, String claim, UUID expected) {
        String value = jwt.getClaimAsString(claim);
        return value != null && !value.isBlank() && expected != null && !value.equalsIgnoreCase(expected.toString());
    }

    private static void contextHeaders(HttpHeaders headers, InviteCommand command) {
        headers.set("X-Tenant-Id", command.tenantId().toString());
        headers.set("X-Organization-Id", command.kernelOrganizationId().toString());
    }

    /**
     * The Kernel answers {@code EMPLOYEE_MEMBERSHIP_DUPLICATE} both for an active member and for any refused insert.
     * An active member is linked as is. Otherwise the refusal is most often a matricule collision: the Kernel keeps
     * one matricule counter per site but requires matricules unique across the organization, and rolls the counter
     * back on failure. The invitation is then sent again on the site whose counter is the furthest ahead.
     */
    private Mono<InvitedEmployee> resolveConflict(InviteCommand command, WebClientResponseException conflict) {
        JsonNode body = readJson(conflict.getResponseBodyAsString());
        if (!DUPLICATE.equals(body.path("errorCode").asText(""))) {
            return Mono.error(conflict);
        }
        UUID conflictingUser = conflictingUser(body.path("message").asText(""));
        return listMembers(command)
                .onErrorResume(e -> Mono.error(conflict))
                .flatMap(members -> {
                    for (JsonNode member : members) {
                        boolean samePerson = command.email().equalsIgnoreCase(member.path("email").asText(""))
                                || (conflictingUser != null && conflictingUser.equals(uuid(member, "userId")));
                        if (!samePerson) {
                            continue;
                        }
                        if ("ACTIVE".equalsIgnoreCase(member.path("status").asText(""))) {
                            return Mono.fromCallable(() -> parseInvitedEmployee(member))
                                    .onErrorResume(e -> Mono.error(conflict));
                        }
                        // A pending or removed membership is reissued in place, without a new matricule.
                        return Mono.<InvitedEmployee>error(conflict);
                    }
                    List<Optional<UUID>> sites = matriculeSites(members, command.kernelAgencyId());
                    if (sites.isEmpty()) {
                        return Mono.<InvitedEmployee>error(conflict);
                    }
                    return retryOnSites(command, sites, 0);
                });
    }

    private Mono<List<JsonNode>> listMembers(InviteCommand command) {
        return kernelUserWebClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/employees")
                        .queryParam("organizationId", command.kernelOrganizationId())
                        .build())
                .headers(headers -> contextHeaders(headers, command))
                .retrieve()
                .bodyToMono(String.class)
                .map(AgencyEmployeeInviteClient::readJson)
                .map(envelope -> {
                    JsonNode data = envelope.path("data");
                    if (!data.isArray()) {
                        throw new IllegalStateException("Unexpected Kernel employee list");
                    }
                    List<JsonNode> members = new ArrayList<>();
                    data.forEach(members::add);
                    return members;
                })
                .switchIfEmpty(Mono.error(new IllegalStateException("Empty Kernel employee list")));
    }

    /** Sites holding a matricule, highest matricule first, without the one already refused. */
    private static List<Optional<UUID>> matriculeSites(List<JsonNode> members, UUID refused) {
        List<JsonNode> numbered = members.stream()
                .filter(m -> !"REMOVED".equalsIgnoreCase(m.path("status").asText("")))
                .filter(m -> matriculeNumber(m) >= 0)
                .sorted(Comparator.comparingLong(AgencyEmployeeInviteClient::matriculeNumber).reversed())
                .toList();
        Set<Optional<UUID>> sites = new LinkedHashSet<>();
        for (JsonNode member : numbered) {
            UUID site = uuid(member, "agencyId");
            if (!Objects.equals(site, refused)) {
                sites.add(Optional.ofNullable(site));
            }
        }
        return sites.stream().limit(MAX_SITE_RETRIES).toList();
    }

    private static long matriculeNumber(JsonNode member) {
        Matcher matcher = TRAILING_NUMBER.matcher(member.path("matricule").asText(""));
        return matcher.find() ? Long.parseLong(matcher.group(1)) : -1;
    }

    private Mono<InvitedEmployee> retryOnSites(InviteCommand command, List<Optional<UUID>> sites, int index) {
        if (index >= sites.size()) {
            log.warn("[AgencyInvite] Matricule collision not resolved tenantId={} orgId={} email={}",
                    command.tenantId(), command.kernelOrganizationId(), LogMasking.email(command.email()));
            return Mono.error(new TntConflictException("KERNEL_MATRICULE_CONFLICT",
                    "Le Kernel n'a pas pu attribuer de matricule à " + command.email()
                            + ". Contactez l'administrateur de la plateforme."));
        }
        UUID site = sites.get(index).orElse(null);
        log.info("[AgencyInvite] Retrying invitation on matricule site orgId={} site={}",
                command.kernelOrganizationId(), site);
        return sendInvite(command, site)
                .onErrorResume(WebClientResponseException.class, e -> {
                    String code = readJson(e.getResponseBodyAsString()).path("errorCode").asText("");
                    if (DUPLICATE.equals(code) || "AGENCY_NOT_FOUND".equals(code)) {
                        return retryOnSites(command, sites, index + 1);
                    }
                    return Mono.error(e);
                });
    }

    /** The Kernel's message reads "User {userId} is already an employee of organization {organizationId}." */
    private static UUID conflictingUser(String message) {
        Matcher matcher = CONFLICTING_USER.matcher(message);
        return matcher.find() ? UUID.fromString(matcher.group(1)) : null;
    }

    private static Throwable mapError(InviteCommand command, Throwable error) {
        String email = command.email();
        if (!(error instanceof WebClientResponseException e)) {
            log.warn("[AgencyInvite] Kernel unreachable tenantId={} email={}: {}",
                    command.tenantId(), LogMasking.email(email), error.toString());
            return new TntValidationException(FAILED,
                    "Le Kernel n'a pas répondu pour inviter " + email + ". Réessayez dans un instant.", null);
        }
        int status = e.getStatusCode().value();
        String raw = e.getResponseBodyAsString();
        log.warn("[AgencyInvite] Invite failed tenantId={} orgId={} email={} status={}: {}",
                command.tenantId(), command.kernelOrganizationId(), LogMasking.email(email), status,
                LogMasking.scrubEmails(raw));
        JsonNode body = readJson(raw);
        String code = body.path("errorCode").asText("");
        String detail = body.path("message").asText(body.path("detail").asText(""));

        return switch (code) {
            case "ORGANIZATION_SERVICE_NOT_SUBSCRIBED" -> new TntValidationException("KERNEL_HRM_NOT_SUBSCRIBED",
                    "Le service HRM n'est pas activé sur l'organisation Yowyob de cette agence. "
                            + "Souscrivez-y depuis votre espace Yowyob, puis réessayez.", null);
            case "CLIENT_APPLICATION_SERVICE_NOT_ALLOWED" -> new TntValidationException("KERNEL_HRM_NOT_ALLOWED",
                    "L'application TiiBnTick n'est pas autorisée à utiliser le service HRM du Kernel. "
                            + "Contactez l'administrateur de la plateforme.", null);
            case "ORGANIZATION_BLOCKED" -> new TntValidationException("KERNEL_ORGANIZATION_BLOCKED",
                    "L'organisation Yowyob de cette agence est bloquée : "
                            + shorten(detail, "vérifiez son statut depuis votre espace Yowyob."), null);
            case "FREELANCE_LIMIT_REACHED" -> new TntConflictException("KERNEL_FREELANCE_LIMIT_REACHED",
                    shorten(detail, "Une organisation freelance ne peut pas accueillir d'autres membres."));
            case "EMPLOYEE_MEMBERSHIP_DUPLICATE" -> new TntConflictException("KERNEL_EMPLOYEE_ALREADY_MEMBER",
                    email + " fait déjà partie de l'organisation Yowyob de cette agence.");
            case "AGENCY_NOT_FOUND" -> new TntValidationException("KERNEL_AGENCY_NOT_FOUND",
                    "Le site Kernel lié à cette antenne ou à ce hub est introuvable dans l'organisation Yowyob.", null);
            case "ORGANIZATION_NOT_FOUND" -> new TntValidationException("KERNEL_ORGANIZATION_NOT_FOUND",
                    "L'organisation Yowyob liée à cette agence est introuvable.", null);
            case "ORGANIZATION_FORBIDDEN" -> new TntUnauthorizedException("KERNEL_INVITE_FORBIDDEN",
                    "Invitation refusée par le Kernel : " + shorten(detail, "accès refusé."));
            default -> byStatus(status, email, detail);
        };
    }

    private static Throwable byStatus(int status, String email, String detail) {
        return switch (status) {
            case 401 -> new TntUnauthorizedException("KERNEL_SESSION_REJECTED",
                    "Le Kernel a refusé votre session. Reconnectez-vous puis réessayez.");
            case 403 -> new TntUnauthorizedException("KERNEL_INVITE_FORBIDDEN",
                    "Seul le propriétaire ou un administrateur de l'organisation Yowyob peut inviter du personnel.");
            case 404 -> new TntValidationException(FAILED,
                    "Compte ou organisation introuvable côté Kernel pour " + email + ".", null);
            case 409 -> new TntConflictException(FAILED,
                    "Le Kernel refuse d'inviter " + email + " : " + shorten(detail, "conflit avec un membre existant."));
            case 400, 422 -> new TntValidationException(FAILED,
                    "Invitation refusée par le Kernel : " + shorten(detail, "informations invalides."), null);
            case 429 -> new TntValidationException(FAILED,
                    "Trop de demandes envoyées au Kernel. Patientez quelques instants avant de réessayer.", null);
            default -> new TntValidationException(FAILED,
                    "Impossible d'inviter " + email + " (Kernel HTTP " + status + ").", null);
        };
    }

    private static String shorten(String detail, String fallback) {
        if (detail == null || detail.isBlank()) {
            return fallback;
        }
        return detail.length() > 180 ? detail.substring(0, 180) + "…" : detail;
    }

    private static JsonNode readJson(String raw) {
        try {
            JsonNode node = raw == null || raw.isBlank() ? null : JSON.readTree(raw);
            return node != null && node.isObject() ? node : JSON.createObjectNode();
        } catch (Exception ignored) {
            return JSON.createObjectNode();
        }
    }

    private static InvitedEmployee parseInvitedEmployee(JsonNode data) {
        UUID userId = uuid(data, "userId");
        if (userId == null) {
            throw new TntValidationException(FAILED, "La réponse du Kernel ne contient pas le compte invité.", null);
        }
        UUID actorId = uuid(data, "actorId");
        return new InvitedEmployee(userId, actorId != null ? actorId : userId, data.path("email").asText(null));
    }

    private static UUID uuid(JsonNode data, String field) {
        String raw = data == null ? "" : data.path(field).asText("");
        if (raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
