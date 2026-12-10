package com.Buy.Metal.Dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentCreateRequest {

    @NotBlank(message = "Order reference is required")
    private String orderReference;

    @NotBlank(message = "Payment status is required")
    private String paymentStatus;

    private String paymentMethod;
}
