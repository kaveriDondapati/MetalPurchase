package com.Buy.Metal.controller;

import com.Buy.Metal.Dto.CheckoutRequest;
import com.Buy.Metal.Dto.OrderResponse;
import com.Buy.Metal.Dto.OrderTracking;
import com.Buy.Metal.Dto.PaymentMethodRequest;
import com.Buy.Metal.Service.OrderService;
import com.Buy.Metal.Service.TrackingService;
import com.Buy.Metal.entity.Orders;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final TrackingService trackingService;

    @PostMapping("/checkout")
    public ResponseEntity<OrderResponse> checkout(@Valid @RequestBody CheckoutRequest request) {
        Orders order = orderService.checkout(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.toOrderResponse(order));
    }

    @GetMapping("/my-orders")
    public ResponseEntity<List<OrderResponse>> getMyOrders() {
        return ResponseEntity.ok(orderService.getMyOrders());
    }

    @GetMapping("/track/{orderReference}")
    public ResponseEntity<OrderTracking> trackOrder(@PathVariable String orderReference) {
        return ResponseEntity.ok(trackingService.getTracking(orderReference));
    }
    @PostMapping("/{orderReference}/payment-method")
    public ResponseEntity<OrderResponse> selectPaymentMethod(@PathVariable String orderReference, @RequestBody PaymentMethodRequest request) {

        Orders order = orderService.selectPaymentMethod(orderReference, request.getPaymentMethod().name());

        return ResponseEntity.ok(orderService.toOrderResponse(order));
    }
}
