package com.Buy.Metal.Service;

import com.Buy.Metal.Dto.OrderItemResponse;
import com.Buy.Metal.Dto.OrderResponse;
import com.Buy.Metal.entity.Orders;
import com.Buy.Metal.entity.OrderItems;

public class OrderMapper {

    public static OrderResponse toResponse(
            Orders order,
            String customerEmail,
            String customerPhone) {

        OrderResponse.DeliveryDetails delivery = null;

        if ("PHYSICAL".equalsIgnoreCase(order.getFulfillmentType())) {

            delivery = OrderResponse.DeliveryDetails.builder()
                    .recipientName(order.getRecipientName())
                    .recipientPhone(order.getRecipientPhone())
                    .deliveryAddress(order.getDeliveryAddress())
                    .deliveryCity(order.getCity())
                    .deliveryState(order.getState())
                    .deliveryPostalCode(order.getPincode())
                    .build();
        }

        return OrderResponse.builder()
                .id(order.getId())
                .orderReference(order.getOrderReference())
                .fulfillmentType(order.getFulfillmentType())
                .orderStatus(order.getOrderStatus())
                .allocationStatus(order.getAllocationStatus())
                .paymentMethod(order.getPaymentMethod())
                .customer(order.getCustomerUsername())
                .customerEmail(customerEmail)
                .customerPhone(customerPhone)
//                .subtotal(order.getSubtotal())
//                .makingCharges(order.getMakingCharges())
//                .gst(order.getGstAmount())
//                .totalAmount(order.getTotalAmount())
                .createdAt(order.getCreatedAt())
                .deliveryDetails(delivery)
                .items(order.getItems().stream()
                        .map(OrderMapper::toItemResponse)
                        .toList())
                .build();
    }

    private static OrderItemResponse toItemResponse(OrderItems item) {

        return OrderItemResponse.builder()
                .metalName(item.getMetal().getName())
                .purity(item.getPurity())
                .productType(item.getProductType())
                .grams(item.getGrams())
                .pricePerGram(item.getPricePerGram())
                .priceDate(item.getPriceDate())
                .metalAmount(item.getMetalAmount())
                .makingCharges(item.getMakingCharges())
                .gstAmount(item.getGstAmount())
                .totalAmount(item.getTotalAmount())
                .build();
    }
}
