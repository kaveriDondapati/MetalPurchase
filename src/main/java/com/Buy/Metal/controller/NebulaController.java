package com.Buy.Metal.controller;

import com.Buy.Metal.Service.MetalsDevService;
import com.Buy.Metal.Service.NebulaPriceService;
import com.Buy.Metal.Service.PurchaseQuoteService;
import com.Buy.Metal.entity.MetalPrice;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/metalprices")
@RequiredArgsConstructor
@Tag(name = "Metals Prices" , description = "Latest prices for metals")
public class NebulaController {
    private final NebulaPriceService nebulaPriceService;
    private final MetalsDevService metalsDevPriceService;
    private final PurchaseQuoteService purchaseQuoteService;

    @PostMapping("/gold/{metalId}")
    public ResponseEntity<List<MetalPrice>> refreshGoldRates(@PathVariable Long metalId) {

        return ResponseEntity.ok(nebulaPriceService.fetchAndSaveAllGoldRates(metalId));
    }

    @PostMapping("/silver/{metalId}")
    public ResponseEntity<List<MetalPrice>> refreshSilverRates(@PathVariable Long metalId) {

        return ResponseEntity.ok(nebulaPriceService.fetchAndSaveSilverRates(metalId));
    }

    @PostMapping("/copper/{metalId}")
    public ResponseEntity<List<MetalPrice>> refreshCopperRates(@PathVariable Long metalId) {

        return ResponseEntity.ok(metalsDevPriceService.fetchAndSaveCopperRate(metalId));
    }
    @GetMapping("/Allmetals")
    public ResponseEntity<?> getAllMetalPrices() {

        return ResponseEntity.ok(purchaseQuoteService.getAllLatestPrices());
    }
}
