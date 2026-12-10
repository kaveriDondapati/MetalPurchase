package com.Buy.Metal.Repository;

import com.Buy.Metal.entity.MetalLedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MetalLedgerRepository extends JpaRepository<MetalLedgerEntry, Long> {

    List<MetalLedgerEntry> findByCustomerUsernameOrderByCreatedAtDesc(
            String customerUsername);
}
