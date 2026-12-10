package com.Buy.Metal.Service;

import com.Buy.Metal.Enum.AllocationStatus;
import com.Buy.Metal.Repository.AppUserRepository;
import com.Buy.Metal.Repository.CustodyBalanceRepository;
import com.Buy.Metal.Repository.CustomerHoldingRepository;
import com.Buy.Metal.Repository.MetalLedgerRepository;
import com.Buy.Metal.Repository.OrderRepository;
import com.Buy.Metal.entity.AppUser;
import com.Buy.Metal.entity.CustodyBalance;
import com.Buy.Metal.entity.Metal;
import com.Buy.Metal.entity.MetalLedgerEntry;
import com.Buy.Metal.entity.OrderItems;
import com.Buy.Metal.entity.Orders;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MetalAllocationServiceTests {

    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final AppUserRepository appUserRepository = mock(AppUserRepository.class);
    private final CustodyBalanceRepository custodyBalanceRepository =
            mock(CustodyBalanceRepository.class);
    private final CustomerHoldingRepository customerHoldingRepository =
            mock(CustomerHoldingRepository.class);
    private final MetalLedgerRepository metalLedgerRepository =
            mock(MetalLedgerRepository.class);
    private final MetalAllocationService allocationService = new MetalAllocationService(
            orderRepository,
            appUserRepository,
            custodyBalanceRepository,
            customerHoldingRepository,
            metalLedgerRepository);

    @Test
    void allocatesCustodyAndUpdatesHoldingAndLedger() {
        Metal gold = Metal.builder().id(1L).name("Gold").build();
        Orders order = paidOrder(List.of(orderItem(gold, "22K", "2.0000")));
        CustodyBalance custodyBalance = CustodyBalance.builder()
                .metal(gold)
                .purity("22K")
                .availableGrams(new BigDecimal("10.0000"))
                .allocatedGrams(BigDecimal.ZERO)
                .build();
        when(orderRepository.findByOrderReferenceForUpdate("MET-42"))
                .thenReturn(Optional.of(order));
        when(appUserRepository.findByUsernameForUpdate("alice"))
                .thenReturn(Optional.of(AppUser.builder().username("alice").build()));
        when(custodyBalanceRepository.findByMetalIdAndPurityForUpdate(1L, "22K"))
                .thenReturn(Optional.of(custodyBalance));
        when(customerHoldingRepository.findForUpdate("alice", 1L, "22K"))
                .thenReturn(Optional.empty());
        when(custodyBalanceRepository.save(any(CustodyBalance.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(customerHoldingRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(metalLedgerRepository.save(any(MetalLedgerEntry.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(orderRepository.save(order)).thenReturn(order);

        var response = allocationService.allocatePaidOrder("MET-42");

        assertEquals(AllocationStatus.ALLOCATED.name(), response.getAllocationStatus());
        assertEquals(new BigDecimal("8.0000"), custodyBalance.getAvailableGrams());
        assertEquals(new BigDecimal("2.0000"), custodyBalance.getAllocatedGrams());

        ArgumentCaptor<MetalLedgerEntry> ledgerCaptor =
                ArgumentCaptor.forClass(MetalLedgerEntry.class);
        verify(metalLedgerRepository).save(ledgerCaptor.capture());
        assertEquals(new BigDecimal("2.0000"), ledgerCaptor.getValue().getBalanceAfterGrams());
    }

    @Test
    void leavesEntireOrderPendingWhenAnyMetalIsUnavailable() {
        Metal gold = Metal.builder().id(1L).name("Gold").build();
        Metal silver = Metal.builder().id(2L).name("Silver").build();
        Orders order = paidOrder(List.of(
                orderItem(gold, "22K", "2.0000"),
                orderItem(silver, "999", "3.0000")));
        CustodyBalance goldBalance = CustodyBalance.builder()
                .metal(gold)
                .purity("22K")
                .availableGrams(new BigDecimal("10.0000"))
                .allocatedGrams(BigDecimal.ZERO)
                .build();
        when(orderRepository.findByOrderReferenceForUpdate("MET-42"))
                .thenReturn(Optional.of(order));
        when(appUserRepository.findByUsernameForUpdate("alice"))
                .thenReturn(Optional.of(AppUser.builder().username("alice").build()));
        when(custodyBalanceRepository.findByMetalIdAndPurityForUpdate(1L, "22K"))
                .thenReturn(Optional.of(goldBalance));
        when(custodyBalanceRepository.findByMetalIdAndPurityForUpdate(2L, "999"))
                .thenReturn(Optional.empty());
        when(orderRepository.save(order)).thenReturn(order);

        var response = allocationService.allocatePaidOrder("MET-42");

        assertEquals(AllocationStatus.PENDING.name(), response.getAllocationStatus());
        assertEquals("PAID", order.getOrderStatus());
        assertEquals(new BigDecimal("10.0000"), goldBalance.getAvailableGrams());
        verify(custodyBalanceRepository, never()).save(any(CustodyBalance.class));
        verify(customerHoldingRepository, never()).save(any());
        verify(metalLedgerRepository, never()).save(any(MetalLedgerEntry.class));
    }

    private Orders paidOrder(List<OrderItems> items) {
        Orders order = Orders.builder()
                .orderReference("MET-42")
                .customerUsername("alice")
                .orderStatus("PAID")
                .allocationStatus(AllocationStatus.NOT_ALLOCATED.name())
                .items(items)
                .build();
        items.forEach(item -> item.setOrder(order));
        return order;
    }

    private OrderItems orderItem(Metal metal, String purity, String grams) {
        return OrderItems.builder()
                .metal(metal)
                .purity(purity)
                .grams(new BigDecimal(grams))
                .build();
    }
}
