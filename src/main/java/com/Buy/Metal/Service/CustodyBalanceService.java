package com.Buy.Metal.Service;

import com.Buy.Metal.Dto.CustodyBalanceResponse;
import com.Buy.Metal.Exception.ResourceNotFoundException;
import com.Buy.Metal.Repository.CustodyBalanceRepository;
import com.Buy.Metal.Repository.MetalRepository;
import com.Buy.Metal.entity.CustodyBalance;
import com.Buy.Metal.entity.Metal;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CustodyBalanceService {

    private final CustodyBalanceRepository custodyBalanceRepository;
    private final MetalRepository metalRepository;

    @Transactional
    public CustodyBalanceResponse receiveMetal(
            String metalName,
            String purity,
            BigDecimal grams) {
        if (grams == null || grams.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Received grams must be greater than zero");
        }

        Metal metal = findMetal(metalName);
        String normalizedPurity = normalizePurity(purity);
        CustodyBalance balance = custodyBalanceRepository
                .findByMetalIdAndPurityForUpdate(metal.getId(), normalizedPurity)
                .orElseGet(() -> CustodyBalance.builder()
                        .metal(metal)
                        .purity(normalizedPurity)
                        .availableGrams(BigDecimal.ZERO)
                        .allocatedGrams(BigDecimal.ZERO)
                        .build());

        balance.setAvailableGrams(balance.getAvailableGrams().add(grams));
        return toResponse(custodyBalanceRepository.save(balance));
    }

    @Transactional
    public List<CustodyBalanceResponse> getCustodyBalances() {
        return custodyBalanceRepository.findAllByOrderByMetal_NameAscPurityAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CustodyBalanceResponse getCustodyBalance(String metalName, String purity) {
        Metal metal = findMetal(metalName);
        return custodyBalanceRepository
                .findByMetalIdAndPurity(metal.getId(), normalizePurity(purity))
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Custody balance not found"));
    }

    private Metal findMetal(String metalName) {
        if (metalName == null || metalName.isBlank()) {
            throw new IllegalArgumentException("Metal name is required");
        }
        return metalRepository.findByNameIgnoreCase(metalName.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Metal not found: " + metalName));
    }

    private String normalizePurity(String purity) {
        if (purity == null || purity.isBlank()) {
            throw new IllegalArgumentException("Purity is required");
        }
        return purity.trim().toUpperCase(Locale.ROOT);
    }

    private CustodyBalanceResponse toResponse(CustodyBalance balance) {
        return CustodyBalanceResponse.builder()
                .metalName(balance.getMetal().getName())
                .purity(balance.getPurity())
                .availableGrams(balance.getAvailableGrams())
                .allocatedGrams(balance.getAllocatedGrams())
                .build();
    }
}
