package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Response DTO for delivery person details.
 *
 * @author Kengfack Lagrange
 * @date 19/12/2025
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FreelancerDetailsResponse {
    private UUID id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String status;
    private String commercialName;
    private String nuiNumber; // Taxpayer Number / NINE
    @JsonProperty("nuiPhoto")
    private String nuiPhoto; // Path to NIU photo

    private String street;
    private String city;

    // Personal Info
    private String nationalId;
    private String photoCard;
    private String cniRecto;
    private String cniVerso;
    private Boolean idCardVerified; // Derived or stored? Assuming manual verification for now

    // Vehicle Info
    private String vehicleType; // From LogisticsType
    private String vehicleBrand; // Placeholder/Future
    private String vehicleModel; // Placeholder/Future
    private String vehicleRegNumber; // Plate number
    private String vehicleColor;
    private String vehicleFrontPhoto;
    private String vehicleBackPhoto;
    private Double trunkLength;
    private Double trunkWidth;
    private Double trunkHeight;
    private String trunkDimensionUnit;
    private Boolean vehicleRegVerified; // Placeholder
    private Boolean insuranceVerified; // Placeholder

    // Meta
    private String createdAt;
    private String updatedAt;

    /**
     * What anyone who is not the courier (nor an administrator) may see: the name and the vehicle, never the contact
     * data nor the identity documents (audit 2026-12-25, F1). A copy: the full response is left untouched.
     */
    public FreelancerDetailsResponse publicView() {
        FreelancerDetailsResponse v = new FreelancerDetailsResponse();
        v.setId(id);
        v.setFirstName(firstName);
        v.setLastName(lastName);
        v.setStatus(status);
        v.setCommercialName(commercialName);
        v.setCity(city);
        v.setVehicleType(vehicleType);
        v.setVehicleBrand(vehicleBrand);
        v.setVehicleModel(vehicleModel);
        v.setVehicleColor(vehicleColor);
        v.setVehicleFrontPhoto(vehicleFrontPhoto);
        v.setVehicleBackPhoto(vehicleBackPhoto);
        v.setTrunkLength(trunkLength);
        v.setTrunkWidth(trunkWidth);
        v.setTrunkHeight(trunkHeight);
        v.setTrunkDimensionUnit(trunkDimensionUnit);
        return v;
    }
}
