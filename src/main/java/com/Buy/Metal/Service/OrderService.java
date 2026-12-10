
package com.Buy.Metal.Service;

import com.Buy.Metal.Dto.CheckoutRequest;
import com.Buy.Metal.Enum.ProductType;
import com.Buy.Metal.Dto.OrderResponse;
import com.Buy.Metal.Enum.PaymentMethod;
import com.Buy.Metal.Exception.ResourceNotFoundException;
import com.Buy.Metal.Repository.AppUserRepository;
import com.Buy.Metal.Repository.CartRepository;
import com.Buy.Metal.Repository.OrderRepository;
import com.Buy.Metal.Security.AuthenticatedUser;
import com.Buy.Metal.entity.AppUser;
import com.Buy.Metal.entity.Cart;
import com.Buy.Metal.entity.CartItems;
import com.Buy.Metal.entity.OrderItems;
import com.Buy.Metal.entity.Orders;

import jakarta.transaction.Transactional;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final AuthenticatedUser authenticatedUser;
    private final AppUserRepository appUserRepository;
    private static final BigDecimal MAKING_CHARGE_RATE = new BigDecimal("0.10");

    private static final BigDecimal GST_RATE = new BigDecimal("0.03");

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    @Transactional
    public Orders checkout(CheckoutRequest checkoutRequest) {

        String username = authenticatedUser.getUsername();

        String fulfillmentType = checkoutRequest.getFulfillmentType()
                        .trim().toUpperCase();
        String paymentMethod = normalizePaymentMethod(checkoutRequest.getPaymentMethod());

        if (!fulfillmentType.equals("DIGITAL")
                && !fulfillmentType.equals("PHYSICAL")) {
            throw new IllegalArgumentException("Fulfillment type must be DIGITAL or PHYSICAL");
        }

        if (fulfillmentType.equals("PHYSICAL")) {
            validateDeliveryDetails(checkoutRequest);
        }

        Cart cart = cartRepository
                .findByCustomerUsername(username)
                .orElseThrow(() ->
                        new IllegalStateException("Cart not found"));

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new IllegalStateException("Your cart is empty");
        }

        Orders order = Orders.builder()
                .orderReference(generateOrderReference())
                .customerUsername(username)
                .fulfillmentType(fulfillmentType)
                .paymentMethod(paymentMethod)
                .orderStatus("PENDING_PAYMENT")
                .subtotal(ZERO)
                .makingCharges(ZERO)
                .gstAmount(ZERO)
                .totalAmount(ZERO)
                .recipientName(fulfillmentType.equals("PHYSICAL")
                                ? checkoutRequest.getRecipientName() : null)
                .recipientPhone(fulfillmentType.equals("PHYSICAL")
                                ? checkoutRequest.getRecipientPhone() : null)
                .deliveryAddress(fulfillmentType.equals("PHYSICAL")
                                ? checkoutRequest.getDeliveryAddress() : null)
                .city(fulfillmentType.equals("PHYSICAL")
                                ? checkoutRequest.getCity() : null)
                .state(fulfillmentType.equals("PHYSICAL")
                                ? checkoutRequest.getState() : null)
                .pincode(fulfillmentType.equals("PHYSICAL")
                                ? checkoutRequest.getPincode() : null)
                .build();

        BigDecimal subtotal = ZERO;
        BigDecimal totalMakingCharges = ZERO;
        BigDecimal totalGst = ZERO;
        BigDecimal grandTotal = ZERO;

        for (CartItems cartItem : cart.getItems()) {

            BigDecimal grams = cartItem.getGrams();
            BigDecimal pricePerGram = cartItem.getPricePerGram();

            if (grams == null || pricePerGram == null || grams.compareTo(BigDecimal.ZERO) <= 0 || pricePerGram.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalStateException("Invalid quantity or price in cart");
            }

            BigDecimal metalAmount = grams
                    .multiply(pricePerGram)
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal makingCharges = ProductType.fromStoredValue(cartItem.getProductType())
                    .appliesMakingCharges()
                    ? metalAmount
                            .multiply(MAKING_CHARGE_RATE)
                            .setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

            BigDecimal gstAmount = metalAmount
                    .add(makingCharges)
                    .multiply(GST_RATE)
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal itemTotal = metalAmount
                    .add(makingCharges)
                    .add(gstAmount);

            OrderItems orderItem = OrderItems.builder()
                    .metal(cartItem.getMetal())
                    .purity(cartItem.getPurity())
                    .productType(cartItem.getProductType())
                    .grams(grams)
                    .pricePerGram(pricePerGram)
                    .priceDate(cartItem.getPriceDate())
                    .metalAmount(metalAmount)
                    .makingCharges(makingCharges)
                    .gstAmount(gstAmount)
                    .totalAmount(itemTotal)
                    .build();

            order.addItem(orderItem);

            subtotal = subtotal.add(metalAmount);
            totalMakingCharges =
                    totalMakingCharges.add(makingCharges);
            totalGst = totalGst.add(gstAmount);
            grandTotal = grandTotal.add(itemTotal);
        }


        order.setSubtotal(subtotal);
        order.setMakingCharges(totalMakingCharges);
        order.setGstAmount(totalGst);
        order.setTotalAmount(grandTotal);

        Orders savedOrder = orderRepository.save(order);

        cart.getItems().clear();
        cartRepository.save(cart);

        return savedOrder;
    }

    @Transactional
    public List<OrderResponse> getMyOrders() {
        AppUser customer = getAuthenticatedAppUser();
        return orderRepository.findByCustomerUsernameOrderByCreatedAtDesc(customer.getUsername())
                .stream()
                .map(order -> OrderMapper.toResponse(
                        order, customer.getEmail(), customer.getPhoneNumber()))
                .toList();
    }

    @Transactional
    public OrderResponse toOrderResponse(Orders order) {
        AppUser customer = getAuthenticatedAppUser();
        return OrderMapper.toResponse(
                order, customer.getEmail(), customer.getPhoneNumber());
    }

    private AppUser getAuthenticatedAppUser() {
        return appUserRepository.findById(authenticatedUser.getUsername())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Authenticated user not found"));
    }

    @Transactional
    public Orders getOrderByReference(String orderReference) {

        String username = authenticatedUser.getUsername();
        orderReference = orderReference.trim();

        return orderRepository.findByOrderReference(orderReference)
                .filter(order -> order.getCustomerUsername().equals(username))
                .orElseThrow(() ->
                        new IllegalStateException("Order not found"));
    }

    private String generateOrderReference() {
        return "MET-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase();
    }

    private void validateDeliveryDetails(CheckoutRequest request) {

        if (isBlank(request.getRecipientName())
                || isBlank(request.getRecipientPhone())
                || isBlank(request.getDeliveryAddress())
                || isBlank(request.getCity())
                || isBlank(request.getState())
                || isBlank(request.getPincode())) {

            throw new IllegalArgumentException("All physical delivery details are required");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @Transactional
    public Orders selectPaymentMethod(
            String orderReference,
            String selectedMethod) {

        String username = authenticatedUser.getUsername();

        String method = normalizePaymentMethod(selectedMethod);

        Orders order = orderRepository
                .findByOrderReference(orderReference)
                .filter(o -> o.getCustomerUsername().equals(username))
                .orElseThrow(() ->
                        new IllegalStateException("Order not found"));

        if (!"PENDING_PAYMENT".equals(order.getOrderStatus())
                && !"PAYMENT_FAILED".equals(order.getOrderStatus())) {
            throw new IllegalStateException("Payment method cannot be changed for this order");
        }

        order.setPaymentMethod(method);

        return orderRepository.save(order);
    }

    private String normalizePaymentMethod(String selectedMethod) {
        if (selectedMethod == null || selectedMethod.isBlank()) {
            throw new IllegalArgumentException("Payment method is required");
        }

        try {
            return PaymentMethod.valueOf(selectedMethod.trim().toUpperCase(Locale.ROOT)).name();
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid payment method", exception);
        }
    }

}
