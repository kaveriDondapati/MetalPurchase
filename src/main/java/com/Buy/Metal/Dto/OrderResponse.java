
package com.Buy.Metal.Dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class OrderResponse {

    private Long id;
    private String orderReference;
    private String orderStatus;
    private String allocationStatus;
    private String fulfillmentType;

    private String customer;
    private String customerEmail;
    private String customerPhone;

    private List<OrderItemResponse> items;

//    private BigDecimal subtotal;
//    private BigDecimal makingCharges;
//    private BigDecimal gst;
//    private BigDecimal totalAmount;

    private String paymentMethod;
    private DeliveryDetails deliveryDetails;
@Getter
@Builder
    public static class DeliveryDetails{
    private String recipientName;
    private String recipientPhone;
    private String deliveryAddress;
    private String deliveryCity;
    private String deliveryState;
    private String deliveryPostalCode;
}

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

