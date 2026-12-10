package com.Buy.Metal.Repository;

import com.Buy.Metal.entity.CustomerHolding;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CustomerHoldingRepository extends JpaRepository<CustomerHolding, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select holding from CustomerHolding holding "
            + "where holding.customerUsername = :username "
            + "and holding.metal.id = :metalId and holding.purity = :purity")
    Optional<CustomerHolding> findForUpdate(
            @Param("username") String username,
            @Param("metalId") Long metalId,
            @Param("purity") String purity);

    List<CustomerHolding> findByCustomerUsernameOrderByMetal_NameAscPurityAsc(
            String customerUsername);
}
