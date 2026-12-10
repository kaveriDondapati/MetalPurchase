
package com.Buy.Metal.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "order_items")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItems {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Orders order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "metal_id", nullable = false)
    private Metal metal;

    @Column(nullable = false, length = 10)
    private String purity;

    @Column(name = "product_type", nullable = true, length = 20)
    private String productType;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal grams;

    // Price snapshot at checkout
    @Column(name = "price_per_gram", nullable = false,
            precision = 19, scale = 4)
    private BigDecimal pricePerGram;

    @Column(name = "price_date", nullable = false)
    private LocalDate priceDate;

    @Column(name = "metal_amount", nullable = false,
            precision = 19, scale = 2)
    private BigDecimal metalAmount;

    @Column(name = "making_charges", nullable = false,
            precision = 19, scale = 2)
    private BigDecimal makingCharges;

    @Column(name = "gst_amount", nullable = false,
            precision = 19, scale = 2)
    private BigDecimal gstAmount;

    @Column(name = "total_amount", nullable = false,
            precision = 19, scale = 2)
    private BigDecimal totalAmount;
}

