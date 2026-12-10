package com.Buy.Metal.controller;

import com.Buy.Metal.Dto.MetalRequest;
import com.Buy.Metal.Service.MetalService;
import com.Buy.Metal.entity.Metal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Metals", description = "List and create metals")
public class MetalController {

    private final MetalService metalService;

    @GetMapping("/metals")
    @Operation(summary = "Get all active metals")
    public ResponseEntity<List<Metal>> getAvailableMetals() {
        return ResponseEntity.ok(metalService.getAvailableMetals());
    }

    @GetMapping("/metals/{id}")
    @Operation(summary = "Get a metal by id")
    public ResponseEntity<Metal> getMetal(@PathVariable Long id) {
        return ResponseEntity.ok(metalService.getMetal(id));
    }

}
