package com.yowyob.tiibntick.core.gofreelancer.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * A member of the team of a relay point (chantier "POINT and Market roles"): a manager, a counter operator or a
 * driver, with the contract type of a driver as data (a role says what one may do, the contract says who one is).
 *
 * <p>The row is what POINT trusts to let a member act on the point (see {@code RelayPointAccessGuard}); the TiiBnTick
 * role is granted in parallel, in the Core and then in the Kernel, scoped to the Kernel agency of the point
 * ({@link #roleAssignmentId} keeps the assignment so that removing the member revokes it).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("gofp_relay_point_team_members")
public class GofpRelayPointTeamMember {

    public static final String ACTIVE = "ACTIVE";
    public static final String REVOKED = "REVOKED";
    /** Added by the owner or a manager through the team routes. */
    public static final String SOURCE_TEAM = "TEAM";
    /** Created when a vehicle of the point was put in the courier's hands; ends when the last vehicle is released. */
    public static final String SOURCE_FLEET = "FLEET";
    public static final String PERMANENT = "PERMANENT";
    public static final String INDEPENDENT = "INDEPENDENT";

    @Id
    private UUID id;
    @Column("relay_point_id")
    private UUID relayPointId;
    @Column("user_id")
    private UUID userId;
    @Column("role_code")
    private String roleCode;
    @Column("contract_type")
    private String contractType;
    @Column("status")
    private String status;
    @Column("source")
    private String source;
    @Column("role_assignment_id")
    private UUID roleAssignmentId;
    @Column("invited_by")
    private UUID invitedBy;
    @Column("created_at")
    private Instant createdAt;
    @Column("revoked_at")
    private Instant revokedAt;
}
