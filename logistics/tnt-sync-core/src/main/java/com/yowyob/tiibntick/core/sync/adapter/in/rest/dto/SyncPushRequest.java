package com.yowyob.tiibntick.core.sync.adapter.in.rest.dto;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SyncPushRequest(
        @Size(max = TntInputLimits.LONG_TEXT) String lastSyncToken,
        List<OfflineOpDto> operations
) {
    public boolean hasOperations() {
        return operations != null && !operations.isEmpty();
    }
}
