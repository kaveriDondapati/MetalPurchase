package com.Buy.Metal.Service;

import com.Buy.Metal.Dto.MetalRequest;
import com.Buy.Metal.Exception.ResourceNotFoundException;
import com.Buy.Metal.Repository.MetalRepository;
import com.Buy.Metal.entity.Metal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MetalService {

    private final MetalRepository metalRepository;

    @Transactional(readOnly = true)
    public List<Metal> getAvailableMetals() {
        return metalRepository.findByActiveTrue();
    }

    @Transactional(readOnly = true)
    public Metal getMetal(Long id) {
        return metalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Metal not found: " + id));
    }

//    @Transactional
//    public Metal createMetal(MetalRequest request) {
//        String name = request.getName().trim();
//        if (metalRepository.findByNameIgnoreCase(name).isPresent()) {
//            throw new IllegalArgumentException("A metal with this name already exists");
//        }
//        Metal metal = Metal.builder()
//                .name(name)
//                .active(request.isActive())
//                .build();
//        return metalRepository.save(metal);
//    }
}
