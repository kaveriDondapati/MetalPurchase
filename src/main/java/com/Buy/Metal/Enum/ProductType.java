package com.Buy.Metal.Enum;

import java.util.Locale;

public enum ProductType {
    JEWELLERY,
    RAW_MATERIAL,
    BISCUIT;

    public static ProductType from(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Product type is required");
        }

        String normalized = value.trim()
                .toUpperCase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_');

        try {
            return ProductType.valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Product type must be JEWELLERY, RAW_MATERIAL, or BISCUIT");
        }
    }

    public static ProductType fromStoredValue(String value) {
        return value == null || value.isBlank() ? JEWELLERY : from(value);
    }

    public boolean appliesMakingCharges() {
        return this == JEWELLERY;
    }
}
