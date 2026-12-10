package com.Buy.Metal.Dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AllocationResponse {

    private String orderReference;
    private String allocationStatus;
}
