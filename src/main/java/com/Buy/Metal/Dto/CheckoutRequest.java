
package com.Buy.Metal.Dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CheckoutRequest {

    @NotBlank(message = "Fulfillment type is required")
    private String fulfillmentType;

    @NotBlank(message = "Payment method is required")
    private String paymentMethod;

    private String recipientName;
    private String recipientPhone;
    private String deliveryAddress;
    private String city;
    private String state;
    private String pincode;
}
