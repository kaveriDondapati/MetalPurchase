package com.Buy.Metal.Service;

import com.Buy.Metal.Dto.CartRequest;
import com.Buy.Metal.Dto.MetalPriceRequest;
import com.Buy.Metal.Repository.CartItemRepository;
import com.Buy.Metal.Repository.CartRepository;
import com.Buy.Metal.Repository.MetalPriceRepository;
import com.Buy.Metal.Repository.MetalRepository;
import com.Buy.Metal.Repository.QuoteRepository;
import com.Buy.Metal.Security.AuthenticatedUser;
import com.Buy.Metal.entity.Cart;
import com.Buy.Metal.entity.Metal;
import com.Buy.Metal.entity.MetalPrice;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MetalNameLookupTests {

    @Test
    void addsCartItemByMetalNameAndLooksUpPriceUsingInternalId() {
        CartRepository cartRepository = mock(CartRepository.class);
        CartItemRepository cartItemRepository = mock(CartItemRepository.class);
        MetalRepository metalRepository = mock(MetalRepository.class);
        MetalPriceRepository metalPriceRepository = mock(MetalPriceRepository.class);
        AuthenticatedUser authenticatedUser = mock(AuthenticatedUser.class);
        CartService cartService = new CartService(
                cartRepository,
                cartItemRepository,
                metalRepository,
                metalPriceRepository,
                authenticatedUser);

        Metal gold = Metal.builder().id(12L).name("Gold").build();
        Cart cart = Cart.builder()
                .customerUsername("alice")
                .items(new ArrayList<>())
                .build();
        when(authenticatedUser.getUsername()).thenReturn("alice");
        when(metalRepository.findByNameIgnoreCase("gOlD")).thenReturn(Optional.of(gold));
        when(metalPriceRepository.findTopByMetalIdAndPurityOrderByPriceDateDesc(12L, "22K"))
                .thenReturn(Optional.of(MetalPrice.builder()
                        .metal(gold)
                        .pricePerGram(new BigDecimal("100"))
                        .priceDate(LocalDate.of(2026, 12, 8))
                        .build()));
        when(cartRepository.findByCustomerUsername("alice")).thenReturn(Optional.of(cart));

        CartRequest request = new CartRequest();
        request.setProductType("JEWELLERY");
        request.setMetalName(" gOlD ");
        request.setPurity("22k");
        request.setGrams(new BigDecimal("2"));

        var response = cartService.addToCart(request);

        assertEquals("Gold", response.getItems().get(0).getMetalName());
        assertEquals("JEWELLERY", response.getItems().get(0).getProductType());
        assertEquals(new BigDecimal("20.00"),
                response.getItems().get(0).getMakingCharges());
        verify(metalRepository).findByNameIgnoreCase("gOlD");
        verify(metalPriceRepository)
                .findTopByMetalIdAndPurityOrderByPriceDateDesc(12L, "22K");
    }

    @Test
    void calculatesPurchaseByMetalNameAndLooksUpPriceUsingInternalId() {
        MetalPriceRepository metalPriceRepository = mock(MetalPriceRepository.class);
        MetalRepository metalRepository = mock(MetalRepository.class);
        QuoteRepository quoteRepository = mock(QuoteRepository.class);
        AuthenticatedUser authenticatedUser = mock(AuthenticatedUser.class);
        PurchaseQuoteService quoteService = new PurchaseQuoteService(
                metalPriceRepository,
                metalRepository,
                quoteRepository,
                authenticatedUser);

        Metal gold = Metal.builder().id(12L).name("Gold").build();
        when(authenticatedUser.getUsername()).thenReturn("alice");
        when(metalRepository.findByNameIgnoreCase("gold")).thenReturn(Optional.of(gold));
        when(metalPriceRepository.findTopByMetalIdAndPurityOrderByPriceDateDesc(12L, "22K"))
                .thenReturn(Optional.of(MetalPrice.builder()
                        .metal(gold)
                        .pricePerGram(new BigDecimal("100"))
                        .priceDate(LocalDate.of(2026, 12, 8))
                        .build()));

        MetalPriceRequest request = new MetalPriceRequest();
        request.setProductType("JEWELLERY");
        request.setPurity("22k");
        request.setGrams(new BigDecimal("2"));

        var response = quoteService.calculatePurchase(" gold ", request);

        assertEquals(12L, response.getMetalId());
        assertEquals("Gold", response.getMetalName());
        assertEquals("JEWELLERY", response.getProductType());
        assertEquals(new BigDecimal("20.00"), response.getMakingCharges());
        verify(metalRepository).findByNameIgnoreCase("gold");
        verify(metalPriceRepository)
                .findTopByMetalIdAndPurityOrderByPriceDateDesc(12L, "22K");
    }

    @Test
    void doesNotApplyMakingChargesToRawMaterialOrBiscuits() {
        MetalPriceRepository metalPriceRepository = mock(MetalPriceRepository.class);
        MetalRepository metalRepository = mock(MetalRepository.class);
        QuoteRepository quoteRepository = mock(QuoteRepository.class);
        AuthenticatedUser authenticatedUser = mock(AuthenticatedUser.class);
        PurchaseQuoteService quoteService = new PurchaseQuoteService(
                metalPriceRepository,
                metalRepository,
                quoteRepository,
                authenticatedUser);

        Metal gold = Metal.builder().id(12L).name("Gold").build();
        when(authenticatedUser.getUsername()).thenReturn("alice");
        when(metalRepository.findByNameIgnoreCase("gold")).thenReturn(Optional.of(gold));
        when(metalPriceRepository.findTopByMetalIdAndPurityOrderByPriceDateDesc(12L, "22K"))
                .thenReturn(Optional.of(MetalPrice.builder()
                        .metal(gold)
                        .pricePerGram(new BigDecimal("100"))
                        .priceDate(LocalDate.of(2026, 12, 8))
                        .build()));

        for (String productType : new String[]{"RAW_MATERIAL", "BISCUIT"}) {
            MetalPriceRequest request = new MetalPriceRequest();
            request.setProductType(productType);
            request.setPurity("22k");
            request.setGrams(new BigDecimal("2"));

            var response = quoteService.calculatePurchase("gold", request);

            assertEquals(BigDecimal.ZERO.setScale(2), response.getMakingCharges());
            assertEquals(new BigDecimal("200.00"), response.getSubtotal());
        }
    }
}
