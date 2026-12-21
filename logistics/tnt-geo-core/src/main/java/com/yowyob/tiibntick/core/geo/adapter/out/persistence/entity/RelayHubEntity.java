package com.yowyob.tiibntick.core.geo.adapter.out.persistence.entity;

import com.yowyob.tiibntick.core.geo.domain.model.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC persistence entity for tnt_geography.relay_hubs.
 *
 * Author: MANFOUO Braun
 */
@Table(schema = "tnt_geography", value = "relay_hubs")
public class RelayHubEntity implements Persistable<UUID> {

    @Id
    @Column("id")
    private UUID id;

    @Transient
    private boolean isNew;

    @Column("tenant_id")
    private UUID tenantId;

    @Column("branch_id")
    private UUID branchId;

    @Column("node_id")
    private String nodeId;

    @Column("capacity_slots")
    private int capacitySlots;

    @Column("current_occupancy")
    private int currentOccupancy;

    @Column("operator_actor_id")
    private String operatorActorId;

    @Column("status")
    private String status;

    @Column("approval_status")
    private String approvalStatus;

    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;

    @Column("revocation_reason")
    private String revocationReason;

    @Column("revoked_at")
    private Instant revokedAt;

    @Column("revoked_by_actor_id")
    private UUID revokedByActorId;

    @Column("kernel_organization_id")
    private UUID kernelOrganizationId;

    @Column("kernel_agency_id")
    private UUID kernelAgencyId;

    public RelayHubEntity() {}

    public static RelayHubEntity fromDomain(RelayHub hub) {
        RelayHubEntity e = new RelayHubEntity();
        e.id = hub.id();
        e.tenantId = hub.tenantId();
        e.branchId = hub.branchId();
        e.nodeId = hub.nodeId().value();
        e.capacitySlots = hub.capacitySlots();
        e.currentOccupancy = hub.currentOccupancy();
        e.operatorActorId = hub.operatorActorId();
        e.status = hub.status().name();
        e.approvalStatus = hub.approvalStatus().name();
        e.createdAt = hub.createdAt();
        e.updatedAt = hub.updatedAt();
        e.revocationReason = hub.revocationReason();
        e.revokedAt = hub.revokedAt();
        e.revokedByActorId = hub.revokedByActorId();
        e.kernelOrganizationId = hub.kernelOrganizationId();
        e.kernelAgencyId = hub.kernelAgencyId();
        return e;
    }

    public RelayHub toDomain() {
        RelayHub hub = RelayHub.rehydrate(
                id, tenantId, branchId,
                RoadNodeId.of(nodeId),
                capacitySlots, currentOccupancy,
                operatorActorId,
                HubStatus.valueOf(status),
                approvalStatus != null ? HubApprovalStatus.valueOf(approvalStatus) : HubApprovalStatus.PENDING,
                createdAt, updatedAt,
                revocationReason, revokedAt, revokedByActorId
        );
        hub.restoreKernelAgency(kernelOrganizationId, kernelAgencyId);
        return hub;
    }

    @Override public boolean isNew()         { return isNew; }
    public void setNew(boolean isNew)       { this.isNew = isNew; }

    public UUID getId()                     { return id; }
    public void setId(UUID id)              { this.id = id; }
    public UUID getTenantId()               { return tenantId; }
    public void setTenantId(UUID t)         { this.tenantId = t; }
    public UUID getKernelOrganizationId()   { return kernelOrganizationId; }
    public void setKernelOrganizationId(UUID k) { this.kernelOrganizationId = k; }
    public UUID getKernelAgencyId()         { return kernelAgencyId; }
    public void setKernelAgencyId(UUID k)   { this.kernelAgencyId = k; }
    public UUID getBranchId()               { return branchId; }
    public void setBranchId(UUID b)         { this.branchId = b; }
    public String getNodeId()               { return nodeId; }
    public void setNodeId(String n)         { this.nodeId = n; }
    public int getCapacitySlots()           { return capacitySlots; }
    public void setCapacitySlots(int c)     { this.capacitySlots = c; }
    public int getCurrentOccupancy()        { return currentOccupancy; }
    public void setCurrentOccupancy(int o)  { this.currentOccupancy = o; }
    public String getOperatorActorId()      { return operatorActorId; }
    public void setOperatorActorId(String o){ this.operatorActorId = o; }
    public String getApprovalStatus()       { return approvalStatus; }
    public void setApprovalStatus(String a) { this.approvalStatus = a; }
    public String getStatus()               { return status; }
    public void setStatus(String s)         { this.status = s; }
    public Instant getCreatedAt()           { return createdAt; }
    public void setCreatedAt(Instant t)     { this.createdAt = t; }
    public Instant getUpdatedAt()           { return updatedAt; }
    public void setUpdatedAt(Instant t)     { this.updatedAt = t; }
    public String getRevocationReason()     { return revocationReason; }
    public void setRevocationReason(String r) { this.revocationReason = r; }
    public Instant getRevokedAt()           { return revokedAt; }
    public void setRevokedAt(Instant t)     { this.revokedAt = t; }
    public UUID getRevokedByActorId()       { return revokedByActorId; }
    public void setRevokedByActorId(UUID a) { this.revokedByActorId = a; }
}
