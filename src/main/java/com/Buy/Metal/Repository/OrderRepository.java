package com.Buy.Metal.Repository;

import com.Buy.Metal.entity.Orders;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;

public interface OrderRepository extends JpaRepository<Orders, Long> {

    Optional<Orders> findByOrderReference(String orderReference);

    List<Orders> findByCustomerUsernameOrderByCreatedAtDesc(String customerUsername);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Orders o where o.orderReference = :orderReference")
    Optional<Orders> findByOrderReferenceForUpdate(
            @Param("orderReference") String orderReference);
}