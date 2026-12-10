package com.Buy.Metal.Service;

import com.Buy.Metal.Repository.AppUserRepository;
import com.Buy.Metal.Repository.CartRepository;
import com.Buy.Metal.Repository.OrderRepository;
import com.Buy.Metal.Security.AuthenticatedUser;
import com.Buy.Metal.entity.AppUser;
import com.Buy.Metal.entity.Orders;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderServiceTests {

    private final CartRepository cartRepository = mock(CartRepository.class);
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final AppUserRepository appUserRepository = mock(AppUserRepository.class);
    private final AuthenticatedUser authenticatedUser = mock(AuthenticatedUser.class);
    private final OrderService orderService =
            new OrderService(cartRepository, orderRepository, authenticatedUser, appUserRepository);

    @Test
    void returnsOnlyOrdersForAuthenticatedCustomer() {
        Orders order = Orders.builder()
                .id(42L)
                .orderReference("MET-ORDER-42")
                .customerUsername("alice")
                .fulfillmentType("DIGITAL")
                .items(List.of())
                .build();
        when(authenticatedUser.getUsername()).thenReturn("alice");
        when(appUserRepository.findById("alice")).thenReturn(Optional.of(AppUser.builder()
                .username("alice")
                .email("alice@example.com")
                .phoneNumber("555-0100")
                .build()));
        when(orderRepository.findByCustomerUsernameOrderByCreatedAtDesc("alice"))
                .thenReturn(List.of(order));

        var orders = orderService.getMyOrders();

        assertEquals(1, orders.size());
        assertEquals(42L, orders.get(0).getId());
        assertEquals("alice", orders.get(0).getCustomer());
        assertEquals("alice@example.com", orders.get(0).getCustomerEmail());
        assertEquals("555-0100", orders.get(0).getCustomerPhone());
        verify(orderRepository).findByCustomerUsernameOrderByCreatedAtDesc("alice");
        verify(appUserRepository).findById("alice");
    }
}
