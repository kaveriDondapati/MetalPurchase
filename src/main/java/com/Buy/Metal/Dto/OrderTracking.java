package com.Buy.Metal.Dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class OrderTracking {

    private String orderReference;
    private String currentStatus;
    private List<TrackingStep> trackingSteps;
    private String fulfillmentType;

    @Getter
    @Builder
    public static class TrackingStep {
        private String status;
        private boolean completed;
        private LocalDateTime updatedAt;
        private String description;
    }
}