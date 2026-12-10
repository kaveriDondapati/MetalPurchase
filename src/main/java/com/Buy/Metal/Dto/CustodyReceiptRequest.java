package com.Buy.Metal.Dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class CustodyReceiptRequest {

    @NotNull
    @DecimalMin(value = "0.0001")
    private BigDecimal grams;
}
