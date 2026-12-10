package com.Buy.Metal.Config;

import com.Buy.Metal.Repository.MetalRepository;
import com.Buy.Metal.entity.Metal;

import lombok.RequiredArgsConstructor;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final MetalRepository metalRepository;

    @Override
    public void run(String... args) {

        ensureMetal("Gold");
        ensureMetal("Silver");

    }

    private Metal ensureMetal(String name) {

        return metalRepository.findByNameIgnoreCase(name)
                .orElseGet(() ->
                        metalRepository.save(
                                Metal.builder()
                                        .name(name)
                                        .active(true)
                                        .build()
                        )
                );
    }
}