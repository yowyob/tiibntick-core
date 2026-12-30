package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AddressDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.PacketDTO;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryNeedRequestDTO {
    private UUID userId;
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String title;
    @Size(max = TntInputLimits.LONG_TEXT)
    private String description;
    @Size(max = TntInputLimits.IMAGE_DATA_URL)
    private String signatureUrl;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String paymentMethod;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String transportMethod;
    /** Lot C-54 — moto, tricycle, taxi, camion, bus (or the core type names); absent / "ANY" = any vehicle. */
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String requiredVehicleType;
    private Double distance;
    private Integer duration;
    private java.time.LocalDateTime pickupDeadline;
    
    // Optional target relay point ID
    private UUID targetRelayPointId;
    
    // Number of days the client wants to keep the parcel at the relay point
    private Integer requestedStorageDays;

    // Address & Packet DTOs
    private AddressDTO pickupAddress;

    // Lot C-56 — contacts typed by the sender: kept on the need, shown to the elected courier.
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String senderFirstName;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String senderLastName;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String senderPhone;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String recipientFirstName;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String recipientLastName;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String recipientPhone;
    /** LA-1ter — optional: lets a recipient who has an account find the parcel and talk about it. */
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String recipientEmail;
    /**
     * D-314 — how the recipient is designated: SELF, ACCOUNT, EXTERNAL, SURPRISE_DISCREET, SURPRISE_SILENT or
     * NO_CONTACT. Absent: read from the contacts typed (a contact → EXTERNAL, none → NO_CONTACT).
     */
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String recipientMode;
    /** D-314 — the TiiBnTick account chosen as recipient (mode ACCOUNT), found with the recipient search. */
    private UUID recipientUserId;
    /** D-314 — surprise only: from when the recipient may be told; absent = when the courier arrives. */
    private java.time.Instant revealAt;
    /** D-314 — surprise only: the gift message (500 characters at most). */
    @Size(max = TntInputLimits.LONG_TEXT)
    private String giftMessage;
    /** D-314 — {@code fr} or {@code en}: the language of the messages sent to the recipient (default: the platform's). */
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String recipientLanguage;
    private AddressDTO deliveryAddress;
    @jakarta.validation.Valid
    private PacketDTO packet;
}
