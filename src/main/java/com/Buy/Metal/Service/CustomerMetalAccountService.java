package com.Buy.Metal.Service;

import com.Buy.Metal.Dto.CustomerHoldingResponse;
import com.Buy.Metal.Dto.MetalLedgerEntryResponse;
import com.Buy.Metal.Repository.CustomerHoldingRepository;
import com.Buy.Metal.Repository.MetalLedgerRepository;
import com.Buy.Metal.Security.AuthenticatedUser;
import com.Buy.Metal.entity.CustomerHolding;
import com.Buy.Metal.entity.MetalLedgerEntry;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerMetalAccountService {

    private final CustomerHoldingRepository customerHoldingRepository;
    private final MetalLedgerRepository metalLedgerRepository;
    private final AuthenticatedUser authenticatedUser;

    @Transactional
    public List<CustomerHoldingResponse> getMyHoldings() {
        String username = authenticatedUser.getUsername();
        return customerHoldingRepository
                .findByCustomerUsernameOrderByMetal_NameAscPurityAsc(username)
                .stream()
                .map(this::toHoldingResponse)
                .toList();
    }

    @Transactional
    public List<MetalLedgerEntryResponse> getMyMetalLedger() {
        String username = authenticatedUser.getUsername();
        return metalLedgerRepository.findByCustomerUsernameOrderByCreatedAtDesc(username)
                .stream()
                .map(this::toLedgerResponse)
                .toList();
    }

    private CustomerHoldingResponse toHoldingResponse(CustomerHolding holding) {
        return CustomerHoldingResponse.builder()
                .metalName(holding.getMetal().getName())
                .purity(holding.getPurity())
                .balanceGrams(holding.getBalanceGrams())
                .build();
    }

    private MetalLedgerEntryResponse toLedgerResponse(MetalLedgerEntry entry) {
        return MetalLedgerEntryResponse.builder()
                .orderReference(entry.getOrder().getOrderReference())
                .metalName(entry.getMetal().getName())
                .purity(entry.getPurity())
                .grams(entry.getGrams())
                .balanceAfterGrams(entry.getBalanceAfterGrams())
                .entryType(entry.getEntryType())
                .createdAt(entry.getCreatedAt())
                .build();
    }
}
