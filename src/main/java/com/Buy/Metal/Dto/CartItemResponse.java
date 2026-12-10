package com.Buy.Metal.Dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Builder
public class CartItemResponse {

    private Long itemId;
    private Long metalId;
    private String metalName;
    private String purity;
    private String productType;

    private BigDecimal grams;
    private BigDecimal pricePerGram;
    private BigDecimal metalAmount;
    private BigDecimal makingCharges;
    private BigDecimal subtotal;
    private BigDecimal gst;
    private BigDecimal totalAmount;

    private LocalDate priceDate;
}

