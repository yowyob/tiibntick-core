package com.yowyob.tiibntick.core.incident.adapter.web.dto;
import com.yowyob.tiibntick.core.incident.domain.enums.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.util.List;
import java.util.UUID;
/**
 * Request DTO for reporting a new incident.
 *
 * <p>Part of the tnt-incident-core module - TiiBnTick Logistics Layer.
 *
 * @author MANFOUO Braun
 * @version 0.0.1
 * @since TiiBnTick Core 0.0.1
 */

@Data @Builder @AllArgsConstructor @NoArgsConstructor
public class ReportIncidentRequest {
    /**
     * Optional and never decisive: the incident is recorded under the tenant of the delivery it is about (found from the
     * delivery alone), so a Go courier does not give one.
     */
    UUID tenantId;
    /** Null for GO/FREELANCER-platform missions, which have no owning agency. */
    UUID agencyId;
    @NotNull UUID missionId;
    @NotNull PlatformType platform;
    @NotNull IncidentType type;
    @NotBlank String description;
    @NotNull UUID reportedByActorId;
    @NotNull ActorRole reportedByRole;
    List<UUID> affectedParcelIds;
    Double currentLat;
    Double currentLng;
    /** Lot L3 (QO-2): "I cannot go on" — the courier forces the incident as blocking. */
    boolean blockingForced;
}
