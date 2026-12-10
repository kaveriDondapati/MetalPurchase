package com.Buy.Metal.Service;

import com.Buy.Metal.Exception.ResourceNotFoundException;
import com.Buy.Metal.Repository.MetalPriceRepository;
import com.Buy.Metal.Repository.MetalRepository;
import com.Buy.Metal.entity.Metal;
import com.Buy.Metal.entity.MetalPrice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MetalsDevService {

    @Qualifier("metalsDevRestClient")
    private final RestClient metalsDevRestClient;

    private final ObjectMapper objectMapper;
    private final MetalRepository metalRepository;
    private final MetalPriceRepository metalPriceRepository;

    @Value("${metals.api.key}")
    private String apiKey;

    private static final String COPPER_PURITY = "100";

    @Transactional
    public List<MetalPrice> fetchAndSaveCopperRate(Long metalId) {

        Metal metal = metalRepository.findById(metalId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Metal not found: " + metalId));

        if (!metal.getName().equalsIgnoreCase("Copper")) {
            throw new IllegalArgumentException(
                    "This API integration supports Copper only");
        }

        try {
            String response = metalsDevRestClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/latest")
                            .queryParam("api_key", apiKey)
                            .queryParam("currency", "INR")
                            .queryParam("unit", "g")
                            .build())
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(response);
            System.out.println("METALS.DEV RESPONSE: " + response);
            System.out.println("API TIMESTAMP: " +
                    root.path("timestamp").asText("MISSING"));
            System.out.println("COPPER RATE: " +
                    root.path("metals").path("copper").asText("MISSING"));

            if (!root.path("status").asText().equalsIgnoreCase("success")) {
                throw new IllegalStateException("Metals.Dev API returned failure: " + root.path("error_message").asText());
            }

            JsonNode copperNode = root.path("metals").path("copper");

            if (copperNode.isMissingNode() || copperNode.isNull()) {
                throw new IllegalStateException(
                        "Copper price is missing from API response");
            }

            BigDecimal pricePerGram =
                    new BigDecimal(copperNode.asText());

            if (pricePerGram.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalStateException("Invalid Copper price received");
            }

            String timestamp = root.path("timestamps")
                    .path("metal")
                    .asText("");

            if (timestamp.isBlank()) {
                throw new IllegalStateException("Metal timestamp missing in Metals.Dev response");
            }

            LocalDate priceDate = OffsetDateTime.parse(timestamp)
                    .atZoneSameInstant(ZoneId.of("Asia/Kolkata"))
                    .toLocalDate();

            BigDecimal pricePer10Gram = pricePerGram
                    .multiply(new BigDecimal("10"))
                    .setScale(4, RoundingMode.HALF_UP);

            MetalPrice metalPrice = metalPriceRepository
                    .findByMetalIdAndPurity(metalId, COPPER_PURITY)
                    .orElseGet(MetalPrice::new);

            metalPrice.setMetal(metal);
            metalPrice.setPurity(COPPER_PURITY);
            metalPrice.setPrice(pricePer10Gram);
            metalPrice.setPricePerGram(pricePerGram.setScale(4, RoundingMode.HALF_UP));
            metalPrice.setPriceDate(priceDate);
            metalPrice.setSource("METAL DEV");

            MetalPrice savedPrice = metalPriceRepository.save(metalPrice);

            return List.of(savedPrice);

        } catch (Exception e) {
            throw new RuntimeException("Unable to fetch Copper rate from Metals.Dev: " + e.getMessage(), e);
        }
    }
}
