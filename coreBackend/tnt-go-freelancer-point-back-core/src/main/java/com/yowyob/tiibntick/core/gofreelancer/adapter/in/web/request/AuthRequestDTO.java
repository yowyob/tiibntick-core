package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthRequestDTO {

    @NotBlank(message = "Email is required")
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String email;

    @NotBlank(message = "Password is required")
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String password;
}
