package com.Buy.Metal.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderTrackingTests {

    @Test
    void usesCreationTimeWhenUpdatedAtIsUnset() {
        OrderTracking tracking = new OrderTracking();
        LocalDateTime beforeCreate = LocalDateTime.now();

        tracking.onCreate();

        LocalDateTime afterCreate = LocalDateTime.now();
        assertNotNull(tracking.getUpdatedAt());
        assertFalse(tracking.getUpdatedAt().isBefore(beforeCreate));
        assertFalse(tracking.getUpdatedAt().isAfter(afterCreate));
    }

    @Test
    void refreshesUpdatedAtWhenEntityIsUpdated() {
        LocalDateTime creationTime = LocalDateTime.now().minusDays(1);
        OrderTracking tracking = OrderTracking.builder()
                .updatedAt(creationTime)
                .build();

        tracking.onUpdate();

        assertTrue(tracking.getUpdatedAt().isAfter(creationTime));
    }
}
