package com.Buy.Metal.Service;

import com.Buy.Metal.entity.Orders;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderMapperTests {

    @Test
    void mapsCustomerContactDetailsToResponse() {
        Orders order = Orders.builder()
                .customerUsername("alice")
                .fulfillmentType("DIGITAL")
                .recipientPhone("555-0100")
                .items(new ArrayList<>())
                .build();

        var response = OrderMapper.toResponse(order, "alice@example.com", "555-0100");

        assertEquals("alice", response.getCustomer());
        assertEquals("alice@example.com", response.getCustomerEmail());
        assertEquals("555-0100", response.getCustomerPhone());
    }
}
