package com.Buy.Metal.Service;

import com.Buy.Metal.Dto.MetalPriceRequest;
import com.Buy.Metal.Dto.MetalPriceResponse;
import com.Buy.Metal.Exception.ResourceNotFoundException;
import com.Buy.Metal.Enum.ProductType;
import com.Buy.Metal.Repository.MetalPriceRepository;
import com.Buy.Metal.Repository.MetalRepository;
import com.Buy.Metal.Repository.QuoteRepository;
import com.Buy.Metal.Security.AuthenticatedUser;
import com.Buy.Metal.entity.Metal;
import com.Buy.Metal.entity.MetalPrice;
import com.Buy.Metal.entity.Quote;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PurchaseQuoteService {

    private final MetalPriceRepository metalPriceRepository;
    private final MetalRepository metalRepository;
    private final QuoteRepository quoteRepository;
    private final AuthenticatedUser authenticatedUser;

    private static final BigDecimal MAKING_CHARGE_PERCENT = new BigDecimal("10");

    private static final BigDecimal GST_PERCENT = new BigDecimal("3");

    @Transactional(readOnly = true)
    public MetalPrice getLatestPrice(String metalName, String purity) {
        Metal metal = findMetalByName(metalName);

        return metalPriceRepository
                .findTopByMetalIdAndPurityOrderByPriceDateDesc(
                        metal.getId(), normalizePurity(purity))
                .orElseThrow(() ->
                        new ResourceNotFoundException("Latest price not available for " + purity));
    }
    public List<MetalPrice> getAllLatestPrices() {
        return metalPriceRepository.findAll();
    }
    @Transactional
    public MetalPriceResponse calculatePurchase(String metalName, MetalPriceRequest request) {
        String username = authenticatedUser.getUsername();

        Metal metal = findMetalByName(metalName);
        Long metalId = metal.getId();

        String selectedPurity = normalizePurity(request.getPurity());
        String productType = ProductType.from(request.getProductType()).name();

        MetalPrice latestPrice = metalPriceRepository
                .findTopByMetalIdAndPurityOrderByPriceDateDesc(metalId, selectedPurity)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Latest price not available for " + selectedPurity));

        BigDecimal grams = request.getGrams();

        if (grams == null ||
                grams.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Grams must be greater than zero");
        }


        BigDecimal pricePerGram = latestPrice.getPricePerGram();

        BigDecimal metalAmount = pricePerGram
                .multiply(grams)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal makingCharges = ProductType.from(productType).appliesMakingCharges()
                ? metalAmount
                        .multiply(MAKING_CHARGE_PERCENT)
                        .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal subtotal = metalAmount.add(makingCharges);

        // GST: 3%
        BigDecimal gst = subtotal
                .multiply(GST_PERCENT)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);

        BigDecimal totalAmount = subtotal.add(gst);


        Quote quote = Quote.builder()
                .customerUsername(username)
                .metal(metal)
                .purity(selectedPurity)
                .productType(productType)
                .grams(grams)
                .pricePerGram(pricePerGram)
                .metalAmount(metalAmount)
                .makingCharges(makingCharges)
                .subtotal(subtotal)
                .gst(gst)
                .totalAmount(totalAmount)
                .quoteDate(LocalDateTime.now())
                .build();

        quoteRepository.save(quote);

        return MetalPriceResponse.builder()
                .metalId(metalId)
                .metalName(metal.getName())
                .purity(selectedPurity)
                .productType(productType)
                .pricePerGram(pricePerGram)
                .grams(grams)
                .metalAmount(metalAmount)
                .makingCharges(makingCharges)
                .makingChargesPercentage(MAKING_CHARGE_PERCENT)
                .subtotal(subtotal)
                .gst(gst)
                .gstPercentage(GST_PERCENT)
                .totalAmount(totalAmount)
                .priceDate(latestPrice.getPriceDate())
                .build();
    }

    private String normalizePurity(String purity) {

        if (purity == null || purity.isBlank()) {
            throw new IllegalArgumentException("Metal purity is required");
        }

        return purity.trim().toUpperCase(Locale.ROOT);
    }

    private Metal findMetalByName(String metalName) {
        if (metalName == null || metalName.isBlank()) {
            throw new IllegalArgumentException("Metal name is required");
        }

        return metalRepository.findByNameIgnoreCase(metalName.trim())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Metal not found: " + metalName));
    }

}