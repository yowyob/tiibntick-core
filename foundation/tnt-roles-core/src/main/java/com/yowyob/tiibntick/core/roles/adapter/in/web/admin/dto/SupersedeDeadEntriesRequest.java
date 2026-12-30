package com.yowyob.tiibntick.core.roles.adapter.in.web.admin.dto;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/**
 * Closes dead Kernel role-sync entries.
 *
 * @param ids    the entries to close — listed explicitly, never "all dead entries", so that a
 *               mistaken call cannot silence an outbox an operator has not looked at
 * @param reason why they no longer matter; stored on each row next to the original failure
 */
public record SupersedeDeadEntriesRequest(List<UUID> ids, @Size(max = TntInputLimits.LONG_TEXT) String reason) {
}
