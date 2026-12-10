
package com.Buy.Metal.Dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class MetalPriceResponse {

        private Long metalId;
        private String metalName;
        private String purity;
        private String productType;

        private BigDecimal pricePerGram;
        private BigDecimal grams;
        private BigDecimal metalAmount;

        private BigDecimal makingCharges;
        private BigDecimal makingChargesPercentage;

        private BigDecimal subtotal;

        private BigDecimal gst;
        private BigDecimal gstPercentage;

        private BigDecimal totalAmount;

        private LocalDate priceDate;
}
