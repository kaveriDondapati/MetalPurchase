package com.Buy.Metal.Dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class CustodyBalanceResponse {

    private String metalName;
    private String purity;
    private BigDecimal availableGrams;
    private BigDecimal allocatedGrams;
}
