package com.Buy.Metal.Dto;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentStatusResponse {
    private String paymentStatus;
    private String paymentMethod;
    private String orderReference;
    private String razorpayPaymentId;
    private String allocationStatus;
}
