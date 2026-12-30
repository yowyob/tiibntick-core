package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lombok.Data;

@Data
public class ContactDTO {
    private UUID id;
    private UUID userId;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String firstName;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String lastName;
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String email;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String phone;
}
