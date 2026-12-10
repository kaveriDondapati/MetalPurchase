package com.Buy.Metal.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "purchase_quotes")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Quote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "metal_id", nullable = false)
    private Metal metal;

    @Column(nullable = false, length = 10)
    private String purity;

    @Column(name = "product_type", nullable = true, length = 20)
    private String productType;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal grams;

    @Column(name = "price_per_gram", nullable = false,
            precision = 19, scale = 4)
    private BigDecimal pricePerGram;

    @Column(name = "metal_amount", nullable = false,
            precision = 19, scale = 2)
    private BigDecimal metalAmount;

    @Column(name = "making_charges", precision = 19, scale = 2)
    private BigDecimal makingCharges;

    @Column(precision = 19, scale = 2)
    private BigDecimal subtotal;

    @Column(precision = 19, scale = 2)
    private BigDecimal gst;

    @Column(name = "total_amount", precision = 19, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "quote_date", nullable = false)
    private LocalDateTime quoteDate;
    @PrePersist
    public void setQuoteDate() {
        if (quoteDate == null) {
            quoteDate = LocalDateTime.now();
        }
    }
    @Column(name = "customer_username", nullable = false)
    private String customerUsername;
}

