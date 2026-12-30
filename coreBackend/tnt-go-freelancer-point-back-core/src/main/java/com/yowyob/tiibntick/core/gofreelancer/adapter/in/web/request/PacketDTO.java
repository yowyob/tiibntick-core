package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PacketDTO {
    private Double weight;
    private Double width;
    private Double height;
    private Double length;
    private Boolean fragile;
    @Size(max = TntInputLimits.LONG_TEXT)
    private String description;
    @Size(max = TntInputLimits.IMAGE_DATA_URL)
    private String photoPacket;
    private Boolean isPerishable;
    private Double thickness;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String designation;
    /**
     * D-368 — value of the goods declared by the sender, in the platform currency (XAF by default). Optional: it caps
     * the indemnity of a loss or a damage and, above the threshold of the administrator, asks for a verified identity.
     */
    private java.math.BigDecimal declaredValue;
}
