package com.Buy.Metal.Repository;

import com.Buy.Metal.entity.Metal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MetalRepository extends JpaRepository<Metal, Long> {

    List<Metal> findByActiveTrue();

    Optional<Metal> findByNameIgnoreCase(String name);
}

