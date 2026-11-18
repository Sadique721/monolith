package com.entitykart.monolith.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PincodeCheckResponse {
    private String pincode;
    private boolean serviceable;
    private String city;
    private String state;
    private Integer estimatedDeliveryDays;
    private String deliveryPromise;
    private boolean codAvailable;
    private String message;
}
