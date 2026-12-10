package com.Buy.Metal.Repository;

import com.Buy.Metal.entity.MetalPrice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MetalPriceRepository extends JpaRepository<MetalPrice, Long> {
    @EntityGraph(attributePaths = "metal")
    Optional<MetalPrice> findTopByMetalIdAndPurityOrderByPriceDateDesc(
            Long metalId, String purity);

    Optional<MetalPrice> findByMetalIdAndPurity(
            Long metalId, String purity);
    List<MetalPrice> findByPriceDate(LocalDate priceDate);
}
