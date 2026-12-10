package com.Buy.Metal.Dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemResponse {

    private String metalName;
    private String purity;
    private String productType;
    private BigDecimal grams;
    private BigDecimal pricePerGram;
    private LocalDate priceDate;
    private BigDecimal metalAmount;
    private BigDecimal makingCharges;
    private BigDecimal gstAmount;
    private BigDecimal totalAmount;
}
