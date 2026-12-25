package com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity;

import com.yowyob.tiibntick.common.persistence.TntPersistableEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(schema = "agency_org", name = "agency_branches")
public class AgencyBranchEntity implements Persistable<UUID>, TntPersistableEntity {

    @Transient @Builder.Default private boolean isNew = true;

    @Override
    public boolean isNew() { return isNew; }

    @Override
    public void markNotNew() { this.isNew = false; }

    @Id
    private UUID id;

    @Column("tenant_id")
    private UUID tenantId;

    @Column("agency_id")
    private UUID agencyId;

    private String name;
    private String code;

    @Column("manager_id")
    private UUID managerId;

    private String status;

    @Column("core_branch_id")
    private UUID coreBranchId;

    /** Kernel AGENCY (site) this branch corresponds to; the token's {@code aid} (D-224). Nullable. */
    @Column("kernel_agency_id")
    private UUID kernelAgencyId;

    /** Cover photo, URL returned by the media upload. Nullable. */
    @Column("photo_url")
    private String photoUrl;

    @Column("addr_street")
    private String addrStreet;

    @Column("addr_landmark")
    private String addrLandmark;

    @Column("addr_quarter")
    private String addrQuarter;

    @Column("addr_city")
    private String addrCity;

    @Column("addr_region")
    private String addrRegion;

    @Column("addr_country")
    private String addrCountry;

    @Column("addr_postal_code")
    private String addrPostalCode;

    @Column("addr_lat")
    private Double addrLat;

    @Column("addr_lon")
    private Double addrLon;

    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;

    private Long version;
}
