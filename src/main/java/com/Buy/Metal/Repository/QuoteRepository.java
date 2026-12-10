package com.Buy.Metal.Repository;

import com.Buy.Metal.entity.Quote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuoteRepository extends JpaRepository<Quote, Long> {
    List<Quote> findAllByOrderByQuoteDateDesc();
}
