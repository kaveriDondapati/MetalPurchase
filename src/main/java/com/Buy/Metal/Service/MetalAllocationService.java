package com.Buy.Metal.Service;

import com.Buy.Metal.Dto.AllocationResponse;
import com.Buy.Metal.Enum.AllocationStatus;
import com.Buy.Metal.Exception.ResourceNotFoundException;
import com.Buy.Metal.Repository.AppUserRepository;
import com.Buy.Metal.Repository.CustodyBalanceRepository;
import com.Buy.Metal.Repository.CustomerHoldingRepository;
import com.Buy.Metal.Repository.MetalLedgerRepository;
import com.Buy.Metal.Repository.OrderRepository;
import com.Buy.Metal.entity.CustodyBalance;
import com.Buy.Metal.entity.CustomerHolding;
import com.Buy.Metal.entity.MetalLedgerEntry;
import com.Buy.Metal.entity.OrderItems;
import com.Buy.Metal.entity.Orders;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MetalAllocationService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final OrderRepository orderRepository;
    private final AppUserRepository appUserRepository;
    private final CustodyBalanceRepository custodyBalanceRepository;
    private final CustomerHoldingRepository customerHoldingRepository;
    private final MetalLedgerRepository metalLedgerRepository;

    @Transactional
    public AllocationResponse allocatePaidOrder(String orderReference) {
        Orders order = orderRepository.findByOrderReferenceForUpdate(orderReference.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (!"PAID".equals(order.getOrderStatus())) {
            throw new IllegalStateException("Only paid orders can be allocated");
        }
        if (AllocationStatus.ALLOCATED.name().equals(order.getAllocationStatus())) {
            return response(order);
        }
        if (order.getItems() == null || order.getItems().isEmpty()) {
            throw new IllegalStateException("Cannot allocate an order without items");
        }

        appUserRepository.findByUsernameForUpdate(order.getCustomerUsername())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

        Map<BalanceKey, BigDecimal> requestedGrams = new LinkedHashMap<>();
        for (OrderItems item : order.getItems()) {
            BalanceKey key = new BalanceKey(item.getMetal().getId(), item.getPurity());
            requestedGrams.merge(key, item.getGrams(), BigDecimal::add);
        }

        Map<BalanceKey, CustodyBalance> custodyBalances = new LinkedHashMap<>();
        for (Map.Entry<BalanceKey, BigDecimal> request : requestedGrams.entrySet()) {
            CustodyBalance balance = custodyBalanceRepository
                    .findByMetalIdAndPurityForUpdate(
                            request.getKey().metalId(), request.getKey().purity())
                    .orElse(null);
            if (balance == null
                    || balance.getAvailableGrams().compareTo(request.getValue()) < 0) {
                order.setAllocationStatus(AllocationStatus.PENDING.name());
                orderRepository.save(order);
                return response(order);
            }
            custodyBalances.put(request.getKey(), balance);
        }

        String customerUsername = order.getCustomerUsername();
        Map<BalanceKey, BigDecimal> ledgerBalances = new LinkedHashMap<>();

        for (Map.Entry<BalanceKey, BigDecimal> request : requestedGrams.entrySet()) {
            BalanceKey key = request.getKey();
            CustodyBalance custodyBalance = custodyBalances.get(key);
            custodyBalance.setAvailableGrams(
                    custodyBalance.getAvailableGrams().subtract(request.getValue()));
            custodyBalance.setAllocatedGrams(
                    custodyBalance.getAllocatedGrams().add(request.getValue()));
            custodyBalanceRepository.save(custodyBalance);

            CustomerHolding holding = customerHoldingRepository
                    .findForUpdate(customerUsername, key.metalId(), key.purity())
                    .orElseGet(() -> CustomerHolding.builder()
                            .customerUsername(customerUsername)
                            .metal(custodyBalance.getMetal())
                            .purity(key.purity())
                            .balanceGrams(ZERO)
                            .build());
            BigDecimal existingBalance = holding.getBalanceGrams() == null
                    ? ZERO
                    : holding.getBalanceGrams();
            ledgerBalances.put(key, existingBalance);
            holding.setBalanceGrams(existingBalance.add(request.getValue()));
            customerHoldingRepository.save(holding);
        }

        for (OrderItems item : order.getItems()) {
            BalanceKey key = new BalanceKey(item.getMetal().getId(), item.getPurity());
            BigDecimal updatedBalance = ledgerBalances.get(key).add(item.getGrams());
            ledgerBalances.put(key, updatedBalance);
            metalLedgerRepository.save(MetalLedgerEntry.builder()
                    .order(order)
                    .orderItem(item)
                    .customerUsername(customerUsername)
                    .metal(item.getMetal())
                    .purity(item.getPurity())
                    .grams(item.getGrams())
                    .balanceAfterGrams(updatedBalance)
                    .entryType("ALLOCATION")
                    .build());
        }

        order.setAllocationStatus(AllocationStatus.ALLOCATED.name());
        orderRepository.save(order);
        return response(order);
    }

    private AllocationResponse response(Orders order) {
        return AllocationResponse.builder()
                .orderReference(order.getOrderReference())
                .allocationStatus(order.getAllocationStatus())
                .build();
    }

    private record BalanceKey(Long metalId, String purity) {
    }
}
