package com.Buy.Metal.controller;

import com.Buy.Metal.Dto.MetalPriceRequest;
import com.Buy.Metal.Dto.MetalPriceResponse;
import com.Buy.Metal.Service.PurchaseQuoteService;
import com.Buy.Metal.entity.MetalPrice;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Purchases", description = "Calculated price for a metal")
public class PurchaseQuoteController {

    private final PurchaseQuoteService metalPriceService;

    @GetMapping("/metal-price/{metalName}")
    @Operation(summary = "Get the latest price for a metal")
    public ResponseEntity<MetalPrice> getLatestPrice(
            @PathVariable String metalName,
            @RequestParam String purity) {
        return ResponseEntity.ok(metalPriceService.getLatestPrice(metalName, purity));
    }

    @PostMapping("/{metalName}/calculate")
    public ResponseEntity<MetalPriceResponse> calculatePurchase(
            @PathVariable String metalName,
            @Valid @RequestBody MetalPriceRequest request) {
        return ResponseEntity.ok(metalPriceService.calculatePurchase(metalName, request));
    }
}
