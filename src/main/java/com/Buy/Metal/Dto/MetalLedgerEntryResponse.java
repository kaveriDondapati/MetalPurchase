package com.Buy.Metal.Dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class MetalLedgerEntryResponse {

    private String orderReference;
    private String metalName;
    private String purity;
    private BigDecimal grams;
    private BigDecimal balanceAfterGrams;
    private String entryType;
    private LocalDateTime createdAt;
}
