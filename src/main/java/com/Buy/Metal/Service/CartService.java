
package com.Buy.Metal.Service;

import com.Buy.Metal.Dto.CartRequest;
import com.Buy.Metal.Dto.CartItemResponse;
import com.Buy.Metal.Dto.CartResponse;

import com.Buy.Metal.Exception.ResourceNotFoundException;
import com.Buy.Metal.Enum.ProductType;

import com.Buy.Metal.Repository.CartItemRepository;
import com.Buy.Metal.Repository.CartRepository;
import com.Buy.Metal.Repository.MetalPriceRepository;
import com.Buy.Metal.Repository.MetalRepository;
import com.Buy.Metal.Security.AuthenticatedUser;

import com.Buy.Metal.entity.Cart;
import com.Buy.Metal.entity.CartItems;
import com.Buy.Metal.entity.Metal;
import com.Buy.Metal.entity.MetalPrice;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final MetalRepository metalRepository;
    private final MetalPriceRepository metalPriceRepository;
    private final AuthenticatedUser authenticatedUser;

    private static final BigDecimal MAKING_CHARGE_PERCENT = new BigDecimal("10");

    private static final BigDecimal GST_PERCENT = new BigDecimal("3");
    @Transactional
    public CartResponse addToCart(CartRequest request) {

        String username = authenticatedUser.getUsername();

        if (request.getGrams() == null ||
                request.getGrams().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Grams must be greater than zero");
        }

        String purity = normalizePurity(request.getPurity());
        String productType = ProductType.from(request.getProductType()).name();

        Metal metal = metalRepository.findByNameIgnoreCase(request.getMetalName().trim())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Metal not found: " + request.getMetalName()));

        MetalPrice latestPrice = metalPriceRepository
                .findTopByMetalIdAndPurityOrderByPriceDateDesc(metal.getId(), purity)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Latest metal price not available"));

        BigDecimal pricePerGram = latestPrice.getPricePerGram();

        if (pricePerGram == null ||
                pricePerGram.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Invalid metal price");
        }


        Cart cart = getOrCreateCart(username);


        CartItems existingItem = cart.getItems()
                .stream()
                .filter(item -> item.getMetal().getId().equals(metal.getId())
                        && item.getPurity().equalsIgnoreCase(purity)
                        && item.getProductType().equalsIgnoreCase(productType))
                .findFirst()
                .orElse(null);

        if (existingItem != null) {
            existingItem.setGrams(existingItem.getGrams().add(request.getGrams()));
            existingItem.setPricePerGram(pricePerGram);
            existingItem.setPriceDate(latestPrice.getPriceDate());

        } else {

            // Add a new metal item
            CartItems item = CartItems.builder()
                    .metal(metal)
                    .purity(purity)
                    .productType(productType)
                    .grams(request.getGrams())
                    .pricePerGram(pricePerGram)
                    .priceDate(latestPrice.getPriceDate())
                    .build();

            cart.addItem(item);
        }

        cartRepository.save(cart);

        return convertToCartResponse(cart);
    }

    // GET CUSTOMER CART
    @Transactional(readOnly = true)
    public CartResponse getMyCart() {

        String username = authenticatedUser.getUsername();

        Cart cart = cartRepository
                .findByCustomerUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Your cart is empty"));

        return convertToCartResponse(cart);
    }

    @Transactional
    public CartResponse updateCartItem(Long itemId, BigDecimal grams) {

        String username = authenticatedUser.getUsername();

        if (grams == null || grams.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Grams must be greater than zero");
        }

        CartItems item = cartItemRepository
                .findByIdAndCartCustomerUsername(itemId, username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Cart item not found"));

        item.setGrams(grams);

        cartItemRepository.save(item);

        return getMyCartAfterUpdate(username);
    }

    @Transactional
    public CartResponse removeCartItem(Long itemId) {

        String username = authenticatedUser.getUsername();

        CartItems item = cartItemRepository
                .findByIdAndCartCustomerUsername(itemId, username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Cart item not found"));

        Cart cart = item.getCart();

        cart.removeItem(item);

        cartRepository.save(cart);

        return convertToCartResponse(cart);
    }

    @Transactional
    public void clearCart() {

        String username = authenticatedUser.getUsername();

        Cart cart = cartRepository
                .findByCustomerUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Cart not found"));

        cart.getItems().clear();

        cartRepository.save(cart);
    }

    // CREATE OR GET CART
    private Cart getOrCreateCart(String username) {

        return cartRepository.findByCustomerUsername(username)
                .orElseGet(() -> {

                    Cart newCart = Cart.builder()
                            .customerUsername(username)
                            .build();

                    return cartRepository.save(newCart);
                });
    }

    // LOAD CART AFTER UPDATE
    private CartResponse getMyCartAfterUpdate(String username) {

        Cart cart = cartRepository
                .findByCustomerUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Cart not found"));

        return convertToCartResponse(cart);
    }

    // NORMALIZE PURITY
    private String normalizePurity(String purity) {

        if (purity == null || purity.isBlank()) {
            throw new IllegalArgumentException("Purity is required");
        }

        return purity.trim().toUpperCase(Locale.ROOT);
    }


    private CartResponse convertToCartResponse(Cart cart) {

        List<CartItemResponse> itemResponses = cart.getItems()
                .stream()
                .map(this::convertToItemResponse)
                .toList();

        BigDecimal estimatedTotal = itemResponses.stream()
                .map(CartItemResponse::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return CartResponse.builder()
                .cartId(cart.getId())
                .customer(cart.getCustomerUsername())
                .items(itemResponses)
                .totalItems(itemResponses.size())
                .estimatedTotal(estimatedTotal)
                .build();
    }

    private CartItemResponse convertToItemResponse(CartItems item) {

        BigDecimal metalAmount = item.getPricePerGram()
                .multiply(item.getGrams())
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal makingCharges = ProductType.fromStoredValue(item.getProductType())
                .appliesMakingCharges()
                ? metalAmount
                        .multiply(MAKING_CHARGE_PERCENT)
                        .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal subtotal = metalAmount.add(makingCharges);

        BigDecimal gst = subtotal
                .multiply(GST_PERCENT)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);

        BigDecimal totalAmount = subtotal.add(gst);

        return CartItemResponse.builder()
                .itemId(item.getId())
                .metalId(item.getMetal().getId())
                .metalName(item.getMetal().getName())
                .purity(item.getPurity())
                .productType(item.getProductType())
                .grams(item.getGrams())
                .pricePerGram(item.getPricePerGram())
                .metalAmount(metalAmount)
                .makingCharges(makingCharges)
                .subtotal(subtotal)
                .gst(gst)
                .totalAmount(totalAmount)
                .priceDate(item.getPriceDate())
                .build();
    }
}

