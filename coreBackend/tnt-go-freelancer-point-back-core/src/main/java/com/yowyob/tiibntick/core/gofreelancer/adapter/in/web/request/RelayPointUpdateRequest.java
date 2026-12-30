package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RelayPointUpdateRequest {
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String name;
    @Size(max = TntInputLimits.IMAGE_DATA_URL)
    private String storefrontPhoto;
    @Size(max = TntInputLimits.IMAGE_DATA_URL)
    private String shopPhoto;
    private UUID addressId;
    private Boolean isActive;

    // ── Storage space dimensions ──────────────────────────────────────────
    /** Length of the hangar/storage room in the unit defined by storageDimensionUnit. */
    private Double storageLength;
    private Double storageWidth;
    private Double storageHeight;
    /** Unit for storage dimensions: "m", "cm", "mm", "in". Defaults to "m" when absent. */
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String storageDimensionUnit;
    /** D-130: storage duration in days of this independent relay (platform bounds, 3–30 by default). */
    private Integer storageDays;
}
