package com.Buy.Metal.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "custody_balances",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_custody_metal_purity",
                columnNames = {"metal_id", "purity"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustodyBalance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "metal_id", nullable = false)
    private Metal metal;

    @Column(nullable = false, length = 10)
    private String purity;

    @Column(name = "available_grams", nullable = false, precision = 19, scale = 4)
    private BigDecimal availableGrams;

    @Builder.Default
    @Column(name = "allocated_grams", nullable = false, precision = 19, scale = 4)
    private BigDecimal allocatedGrams = BigDecimal.ZERO;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void onCreate() {
        if (allocatedGrams == null) {
            allocatedGrams = BigDecimal.ZERO;
        }
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
