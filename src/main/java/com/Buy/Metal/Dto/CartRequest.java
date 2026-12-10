package com.Buy.Metal.Dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
@Getter
@Setter
public class CartRequest {
        @NotBlank(message = "Product type is required")
        private String productType;

        @NotBlank(message = "Metal name is required")
        private String metalName;

        @NotBlank(message = "Purity is required")
        private String purity;

        @NotNull(message = "Grams are required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Grams must be greater than zero")
        private BigDecimal grams;
}
