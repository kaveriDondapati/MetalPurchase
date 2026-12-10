
package com.Buy.Metal.Dto;

import com.Buy.Metal.Enum.FulfillmentType;
import com.Buy.Metal.Enum.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrderCreateRequest {

    @NotNull(message = "Fulfillment type is required")
    private FulfillmentType fulfillmentType;

    @NotNull(message = "Payment method is required")
    private PaymentMethod paymentMethod;

    private boolean disclosuresAccepted;

    private String recipientName;
    private String recipientPhone;
    private String deliveryAddress;
    private String deliveryCity;
    private String deliveryState;
    private String deliveryPostalCode;
    private String deliveryCountry;
}

