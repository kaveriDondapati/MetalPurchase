
package com.Buy.Metal.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Orders {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_reference", nullable = false, unique = true)
    private String orderReference;

    @Column(name = "customer_username", nullable = false)
    private String customerUsername;

    @Column(name = "fulfillment_type", nullable = false)
    private String fulfillmentType; // DIGITAL or PHYSICAL

    @Column(name = "payment_method", nullable = false)
    private String paymentMethod;

    @Column(name = "order_status", nullable = false)
    private String orderStatus; // PENDING_PAYMENT, PAID, etc.

    @Builder.Default
    @Column(name = "allocation_status", length = 30)
    private String allocationStatus = "NOT_ALLOCATED";

    @Column(name = "subtotal", nullable = false, precision = 19, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "making_charges", nullable = false, precision = 19, scale = 2)
    private BigDecimal makingCharges;

    @Column(name = "gst_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal gstAmount;

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalAmount;

    // Physical delivery details
    private String recipientName;

    private String recipientPhone;

    @Column(length = 1000)
    private String deliveryAddress;

    private String city;

    private String state;

    private String pincode;

    @Builder.Default
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL,
            orphanRemoval = true)
    private List<OrderItems> items = new ArrayList<>();

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
        if (allocationStatus == null) {
            allocationStatus = "NOT_ALLOCATED";
        }
    }

    public String getAllocationStatus() {
        return allocationStatus == null ? "NOT_ALLOCATED" : allocationStatus;
    }

    public void addItem(OrderItems item) {
        items.add(item);
        item.setOrder(this);
    }
}

