package com.Buy.Metal.Repository;

import com.Buy.Metal.entity.CartItems;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItems, Long> {
    Optional<CartItems> findByIdAndCartCustomerUsername(Long itemId, String customerUsername);
}
