package com.Buy.Metal.Dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class PaymentCrudResponse {

    private Long id;
    private String orderReference;
    private String paymentMethod;
    private String paymentStatus;
    private BigDecimal amount;
    private String currency;
    private LocalDateTime createdAt;
}
