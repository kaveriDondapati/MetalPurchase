package com.Buy.Metal.Repository;

import com.Buy.Metal.entity.CustodyBalance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface CustodyBalanceRepository extends JpaRepository<CustodyBalance, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select balance from CustodyBalance balance "
            + "where balance.metal.id = :metalId and balance.purity = :purity")
    Optional<CustodyBalance> findByMetalIdAndPurityForUpdate(
            @Param("metalId") Long metalId,
            @Param("purity") String purity);

    Optional<CustodyBalance> findByMetalIdAndPurity(Long metalId, String purity);

    List<CustodyBalance> findAllByOrderByMetal_NameAscPurityAsc();
}
