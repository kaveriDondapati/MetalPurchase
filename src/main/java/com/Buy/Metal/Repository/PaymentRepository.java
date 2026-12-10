package com.Buy.Metal.Repository;

import com.Buy.Metal.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);

    List<Payment> findByOrder_OrderReference(String orderReference);
    List<Payment> findByOrder_CustomerUsernameOrderByCreatedAtDesc(String username);
    Optional<Payment> findTopByOrder_OrderReferenceOrderByCreatedAtDesc(String orderReference);
}
