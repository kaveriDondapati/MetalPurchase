package com.Buy.Metal.Repository;

import com.Buy.Metal.entity.OrderItems;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository
        extends JpaRepository<OrderItems, Long> {
}
