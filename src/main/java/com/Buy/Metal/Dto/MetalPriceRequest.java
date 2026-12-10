package com.Buy.Metal.Dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class MetalPriceRequest {

    @NotBlank(message = "Product type is required")
    private String productType;

    @NotBlank(message = "Please select gold purity")
    private String purity;

    @NotNull(message = "Grams is required")
    @DecimalMin(value = "0.001")
    private BigDecimal grams;
}