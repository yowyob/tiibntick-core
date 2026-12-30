package com.yowyob.tiibntick.core.linkback.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RegisterNetworkNodeRequest(
        @NotNull NodeRefType refType,
        @NotNull UUID refId,
        @Size(max = TntInputLimits.LONG_TEXT) String description,
        @Size(max = TntInputLimits.SHORT_TEXT) String declaredZoneName,
        @Size(max = TntInputLimits.SHORT_TEXT) String declaredCity,
        Integer declaredCapacityParcels
) {
}
