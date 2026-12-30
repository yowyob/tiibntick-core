package com.yowyob.tiibntick.core.accounting.adapter.in.web.dto.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.accounting.domain.model.AccountType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * HTTP request body for creating an account.
 * Author: MANFOUO Braun
 */
public record CreateAccountRequest(
        @Size(max = TntInputLimits.SHORT_TEXT) @NotBlank String code,
        @Size(max = TntInputLimits.SHORT_TEXT) @NotBlank String name,
        @NotNull AccountType type,
        @Size(max = TntInputLimits.SHORT_TEXT) @NotBlank String currency,
        UUID parentAccountId
) {}
