package com.Buy.Metal.Service;

import com.Buy.Metal.Exception.ResourceNotFoundException;
import com.Buy.Metal.Repository.MetalPriceRepository;
import com.Buy.Metal.Repository.MetalRepository;
import com.Buy.Metal.entity.Metal;
import com.Buy.Metal.entity.MetalPrice;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class NebulaPriceService {

    private final MetalPriceRepository metalPriceRepository;
    private final MetalRepository metalRepository;
    private final RestClient nebulaRestClient;
    private final ObjectMapper objectMapper;

    @Value("${nebula.api.key}")
    private String nebulaApiKey;

    @Value("${nebula.api.city:Hyderabad}")
    private String city;

    @Transactional
    public List<MetalPrice> fetchAndSaveAllGoldRates(Long metalId) {

        Metal metal = metalRepository.findById(metalId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Metal not found: " + metalId));

        if (!metal.getName().equalsIgnoreCase("Gold")) {
            throw new IllegalArgumentException("This API supports Gold only");
        }

        try {
            String response = nebulaRestClient.get()
                    .uri("/gold_price?level=retail&rate=daily&city={city}", city)
                    .header("x-api-key", nebulaApiKey)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(response);

            if (root == null || !root.path("success").asBoolean()) {
                throw new IllegalStateException(
                        "Invalid response from Nebula Metals");
            }

            LocalDate priceDate = LocalDate.parse(root.path("date").asText());

            JsonNode prices = root.path("prices");

            Map<String, String> purities = new LinkedHashMap<>();
            purities.put("24K", "gold24k");
            purities.put("22K", "gold22k");
            purities.put("18K", "gold18k");

            List<MetalPrice> savedPrices = new ArrayList<>();

            for (Map.Entry<String, String> entry : purities.entrySet()) {

                String purity = entry.getKey();
                String apiKey = entry.getValue();

                JsonNode basePriceNode = prices.path(apiKey)
                        .path("basePricePerGram");

                if (basePriceNode.isMissingNode() || basePriceNode.isNull() || basePriceNode.asText().isBlank()) {

                    throw new IllegalStateException("Base price missing for " + purity);
                }

                BigDecimal basePricePerGram = new BigDecimal(basePriceNode.asText());

                if (basePricePerGram.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new IllegalStateException("Invalid price for " + purity);
                }

                BigDecimal basePrice10Gram = basePricePerGram
                        .multiply(new BigDecimal("10"))
                        .setScale(4, RoundingMode.HALF_UP);

                MetalPrice metalPrice = metalPriceRepository
                        .findByMetalIdAndPurity(metalId, purity)
                        .orElseGet(MetalPrice::new);

                metalPrice.setMetal(metal);
                metalPrice.setPurity(purity);
                metalPrice.setPrice(basePrice10Gram);
                metalPrice.setPricePerGram(basePricePerGram.setScale(4, RoundingMode.HALF_UP));
                metalPrice.setPriceDate(priceDate);
                metalPrice.setSource("NEBULA");

                savedPrices.add(metalPriceRepository.save(metalPrice));
            }

            return savedPrices;

        } catch (Exception e) {
            throw new RuntimeException("Unable to fetch Gold rates from Nebula: " + e.getMessage(), e);
        }
    }

    @Transactional
    public List<MetalPrice> fetchAndSaveSilverRates(Long metalId) {

        Metal metal = metalRepository.findById(metalId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Metal not found: " + metalId));

        if (!metal.getName().equalsIgnoreCase("Silver")) {
            throw new IllegalArgumentException("This API supports Silver only");
        }

        try {
            String response = nebulaRestClient.get()
                    .uri("/silver_price?level=retail&rate=daily&city={city}", city)
                    .header("x-api-key", nebulaApiKey)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(response);

            if (root == null || !root.path("success").asBoolean()) {
                throw new IllegalStateException("Invalid response from Nebula Silver API");
            }

            LocalDate priceDate = LocalDate.parse(root.path("date").asText());

            JsonNode silver = root.path("prices").path("silver");

            JsonNode basePriceNode = silver.path("basePricePerGram");

            if (basePriceNode.isMissingNode() || basePriceNode.isNull() || basePriceNode.asText().isBlank()) {
                throw new IllegalStateException("Silver base price is missing");
            }

            BigDecimal marketPrice = new BigDecimal(basePriceNode.asText());

            if (marketPrice.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalStateException("Invalid Silver market price");
            }

            Map<String, BigDecimal> purities = new LinkedHashMap<>();

            purities.put("999", new BigDecimal("0.999"));
            purities.put("925", new BigDecimal("0.925"));
            purities.put("900", new BigDecimal("0.900"));

            List<MetalPrice> savedPrices = new ArrayList<>();

            for (Map.Entry<String, BigDecimal> entry
                    : purities.entrySet()) {

                String purity = entry.getKey();
                BigDecimal purityFactor = entry.getValue();

                // Purity-adjusted base price per gram before GST
                BigDecimal basePricePerGram = marketPrice
                        .multiply(purityFactor)
                        .setScale(4, RoundingMode.HALF_UP);

                // Base price for 10 grams before GST
                BigDecimal basePrice10Gram = basePricePerGram
                        .multiply(new BigDecimal("10"))
                        .setScale(4, RoundingMode.HALF_UP);

                MetalPrice metalPrice = metalPriceRepository
                        .findByMetalIdAndPurity(metalId, purity)
                        .orElseGet(MetalPrice::new);

                metalPrice.setMetal(metal);
                metalPrice.setPurity(purity);
                metalPrice.setPrice(basePrice10Gram);
                metalPrice.setPricePerGram(basePricePerGram);
                metalPrice.setPriceDate(priceDate);
                metalPrice.setSource("NEBULA");

                savedPrices.add(metalPriceRepository.save(metalPrice));
            }

            return savedPrices;

        } catch (Exception e) {
            throw new RuntimeException("Unable to fetch Silver rates from Nebula: " + e.getMessage(), e);
        }
    }

}

