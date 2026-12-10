package com.Buy.Metal.controller;

import com.Buy.Metal.Dto.CustomerHoldingResponse;
import com.Buy.Metal.Dto.MetalLedgerEntryResponse;
import com.Buy.Metal.Service.CustomerMetalAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/account/metals")
@RequiredArgsConstructor
public class CustomerMetalAccountController {

    private final CustomerMetalAccountService customerMetalAccountService;

    @GetMapping("/holdings")
    public ResponseEntity<List<CustomerHoldingResponse>> getMyHoldings() {
        return ResponseEntity.ok(customerMetalAccountService.getMyHoldings());
    }

    @GetMapping("/ledger")
    public ResponseEntity<List<MetalLedgerEntryResponse>> getMyLedger() {
        return ResponseEntity.ok(customerMetalAccountService.getMyMetalLedger());
    }
}
