package com.Buy.Metal.controller;

import com.Buy.Metal.Dto.PaymentResponse;
import com.Buy.Metal.Dto.PaymentCreateRequest;
import com.Buy.Metal.Dto.PaymentCrudResponse;
import com.Buy.Metal.Dto.PaymentStatusResponse;
import com.Buy.Metal.Dto.PaymentUpdateRequest;
import com.Buy.Metal.Dto.PaymentVerifyRequest;
import com.Buy.Metal.Service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    public ResponseEntity<PaymentCrudResponse> create(
            @Valid @RequestBody PaymentCreateRequest request) {
        return ResponseEntity.ok(paymentService.createCrudPayment(request));
    }

    @GetMapping
    public ResponseEntity<List<PaymentCrudResponse>> getAll() {
        return ResponseEntity.ok(paymentService.getCrudPayments());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PaymentCrudResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.getCrudPayment(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PaymentCrudResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody PaymentUpdateRequest request) {
        return ResponseEntity.ok(paymentService.updateCrudPayment(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        paymentService.deleteCrudPayment(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{orderReference}/create")
    public ResponseEntity<PaymentResponse> createPayment(
            @PathVariable String orderReference) {
        return ResponseEntity.ok(paymentService.createPayment(orderReference));
    }

    @PostMapping("/verify")
    public ResponseEntity<PaymentStatusResponse> verifyPayment(
            @Valid @RequestBody PaymentVerifyRequest request) {
        return ResponseEntity.ok(paymentService.verifyPayment(request));
    }

    @GetMapping("/{orderReference}/status")
    public ResponseEntity<PaymentStatusResponse> getPaymentStatus(
            @PathVariable String orderReference) {
        return ResponseEntity.ok(paymentService.getPaymentStatus(orderReference));
    }
}
