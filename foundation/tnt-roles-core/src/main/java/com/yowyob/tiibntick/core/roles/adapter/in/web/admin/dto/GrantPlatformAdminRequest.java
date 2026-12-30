package com.yowyob.tiibntick.core.roles.adapter.in.web.admin.dto;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Body of {@code POST /api/v1/admin/platform-admins}: the Kernel user id of the future administrator. */
public record GrantPlatformAdminRequest(
        UUID targetUserId,
        /** Optional. Where the alert e-mail for the beneficiary is sent; used once, never stored. */
        @Size(max = TntInputLimits.MEDIUM_TEXT) String targetEmail) {
}
