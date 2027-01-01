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
 * D-415: a counter shipment of a relay point. The announcement is published for the owner's account, so only this link
 * says it was taken at this point: the point lists, answers and pays the linked announcements and nothing else.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("gofp_relay_point_shipments")
public class GofpRelayPointShipment {
    @Id
    private UUID id;
    @Column("relay_point_id")
    private UUID relayPointId;
    @Column("announcement_id")
    private UUID announcementId;
    @Column("need_id")
    private UUID needId;
    @Column("created_by")
    private UUID createdBy;
    @Column("created_at")
    private Instant createdAt;
}
