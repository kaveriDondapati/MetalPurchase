package com.Buy.Metal.Dto;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {
    private String razorpayOrderId;
    private String razorpayKey;
    private String orderReference;
    private Integer amount;
    private String currency;
}
