package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for delivery person update.
 *
 * @author Kengfack Lagrange
 * @date 19/12/2025
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FreelancerUpdateRequest {
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String firstName;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String lastName;
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String email;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String phone;
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String password;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String commercialName;

    // Sensitive fields
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String commercialRegister;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String logisticsType;
    @Size(max = TntInputLimits.IMAGE_DATA_URL)
    private String backPhoto;
    @Size(max = TntInputLimits.IMAGE_DATA_URL)
    private String frontPhoto;

    // Logistics fields
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String plateNumber;
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String logisticsClass;
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String color;
    private Double tankCapacity;
    private Double length;
    private Double width;
    private Double height;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String unit;
    private Integer totalSeatNumber;

    // Address fields? Usually separate update, but if included:
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String street;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String city;
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String district;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String country;
    @Size(max = TntInputLimits.LONG_TEXT)
    private String description;
}
