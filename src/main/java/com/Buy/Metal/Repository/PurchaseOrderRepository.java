package com.Buy.Metal.Repository;

import com.Buy.Metal.entity.Orders;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface PurchaseOrderRepository extends JpaRepository<Orders, Long> {

    Optional<Orders> findByOrderReference(String orderReference);

    List<Orders> findByCustomerUsernameOrderByCreatedAtDesc(String customerUsername);
}