package com.Buy.Metal.controller;

import com.Buy.Metal.Dto.AllocationResponse;
import com.Buy.Metal.Dto.CustodyBalanceResponse;
import com.Buy.Metal.Dto.CustodyReceiptRequest;
import com.Buy.Metal.Service.CustodyBalanceService;
import com.Buy.Metal.Service.MetalAllocationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class CustodyAdminController {

    private final CustodyBalanceService custodyBalanceService;
    private final MetalAllocationService metalAllocationService;

    @PostMapping("/custody/{metalName}/{purity}/receive")
    public ResponseEntity<CustodyBalanceResponse> receiveMetal(
            @PathVariable String metalName,
            @PathVariable String purity,
            @Valid @RequestBody CustodyReceiptRequest request) {
        return ResponseEntity.ok(custodyBalanceService.receiveMetal(
                metalName, purity, request.getGrams()));
    }

    @GetMapping("/custody")
    public ResponseEntity<List<CustodyBalanceResponse>> getCustodyBalances() {
        return ResponseEntity.ok(custodyBalanceService.getCustodyBalances());
    }

    @GetMapping("/custody/{metalName}/{purity}")
    public ResponseEntity<CustodyBalanceResponse> getCustodyBalance(
            @PathVariable String metalName,
            @PathVariable String purity) {
        return ResponseEntity.ok(custodyBalanceService.getCustodyBalance(metalName, purity));
    }

    @PostMapping("/allocations/{orderReference}/retry")
    public ResponseEntity<AllocationResponse> retryAllocation(
            @PathVariable String orderReference) {
        return ResponseEntity.ok(metalAllocationService.allocatePaidOrder(orderReference));
    }
}
