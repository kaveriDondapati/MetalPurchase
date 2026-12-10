package com.Buy.Metal.Service;

import com.Buy.Metal.Dto.PaymentResponse;
import com.Buy.Metal.Dto.PaymentCreateRequest;
import com.Buy.Metal.Dto.PaymentCrudResponse;
import com.Buy.Metal.Dto.PaymentStatusResponse;
import com.Buy.Metal.Dto.PaymentUpdateRequest;
import com.Buy.Metal.Dto.PaymentVerifyRequest;
import com.Buy.Metal.Enum.PaymentStatus;
import com.Buy.Metal.Exception.ResourceNotFoundException;
import com.Buy.Metal.Repository.OrderRepository;
import com.Buy.Metal.Repository.PaymentRepository;
import com.Buy.Metal.Security.AuthenticatedUser;
import com.Buy.Metal.entity.Orders;
import com.Buy.Metal.entity.Payment;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final String CURRENCY = "INR";

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final AuthenticatedUser authenticatedUser;
    private final PaymentGateway paymentGateway;
    private final TrackingService trackingService;
    private final MetalAllocationService metalAllocationService;

    @Transactional
    public PaymentCrudResponse createCrudPayment(PaymentCreateRequest request) {
        Orders order = getCustomerOrder(request.getOrderReference());
        String status = normalizeCrudStatus(request.getPaymentStatus());
        String method = normalizePaymentMethod(
                request.getPaymentMethod(), order.getPaymentMethod());

        Payment payment = Payment.builder()
                .order(order)
                .paymentMethod(method)
                .paymentStatus(status)
                .amount(order.getTotalAmount())
                .currency(CURRENCY)
                .build();

        syncOrderStatus(order, status);
        return toCrudResponse(paymentRepository.save(payment));
    }

    @Transactional
    public List<PaymentCrudResponse> getCrudPayments() {
        String username = authenticatedUser.getUsername();
        return paymentRepository
                .findByOrder_CustomerUsernameOrderByCreatedAtDesc(username)
                .stream()
                .map(this::toCrudResponse)
                .toList();
    }

    @Transactional
    public PaymentCrudResponse getCrudPayment(Long id) {
        return toCrudResponse(getCustomerPayment(id));
    }

    @Transactional
    public PaymentCrudResponse updateCrudPayment(
            Long id,
            PaymentUpdateRequest request) {
        Payment payment = getCustomerPayment(id);
        String status = normalizeCrudStatus(request.getPaymentStatus());

        if (request.getPaymentMethod() != null
                && !request.getPaymentMethod().isBlank()) {
            payment.setPaymentMethod(
                    request.getPaymentMethod().trim().toUpperCase(Locale.ROOT));
        }
        payment.setPaymentStatus(status);
        syncOrderStatus(payment.getOrder(), status);

        return toCrudResponse(paymentRepository.save(payment));
    }

    @Transactional
    public void deleteCrudPayment(Long id) {
        paymentRepository.delete(getCustomerPayment(id));
    }

    @Transactional
    public PaymentResponse createPayment(String orderReference) {
        Orders order = getCustomerOrder(orderReference);

        if (!"PENDING_PAYMENT".equals(order.getOrderStatus())
                && !"PAYMENT_FAILED".equals(order.getOrderStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Order is not awaiting payment");
        }
        if (order.getPaymentMethod() == null
                || "NOT_INITIATED".equals(order.getPaymentMethod())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Select a payment method before paying");
        }

        Payment latestPayment = paymentRepository
                .findTopByOrder_OrderReferenceOrderByCreatedAtDesc(order.getOrderReference())
                .orElse(null);

        if (latestPayment != null
                && PaymentStatus.SUCCESS.name().equals(latestPayment.getPaymentStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order is already paid");
        }

        if (latestPayment != null
                && PaymentStatus.PENDING.name().equals(latestPayment.getPaymentStatus())
                && latestPayment.getRazorpayOrderId() != null) {
            return toPaymentResponse(latestPayment);
        }

        int amountInPaise = toAmountInPaise(order.getTotalAmount());
        String razorpayOrderId;
        // Razorpay integration is temporarily disabled.
        razorpayOrderId = paymentGateway.createOrder(
                amountInPaise, CURRENCY, order.getOrderReference());

        Payment payment = Payment.builder()
                .order(order)
                .razorpayOrderId(razorpayOrderId)
                .paymentMethod(order.getPaymentMethod())
                .paymentStatus(PaymentStatus.PENDING.name())
                .amount(order.getTotalAmount())
                .currency(CURRENCY)
                .build();

        if ("PAYMENT_FAILED".equals(order.getOrderStatus())) {
            order.setOrderStatus("PENDING_PAYMENT");
            orderRepository.save(order);
        }

        return toPaymentResponse(paymentRepository.save(payment));
    }

    @Transactional
    public PaymentStatusResponse verifyPayment(PaymentVerifyRequest request) {
        String username = authenticatedUser.getUsername();
        Payment payment = paymentRepository.findByRazorpayOrderId(request.getRazorpayOrderId())
                .filter(candidate ->
                        username.equals(candidate.getOrder().getCustomerUsername()))
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));

        if (request.getRazorpaySignature() != null
                && !request.getRazorpaySignature().isBlank()) {
            boolean signatureValid;
            signatureValid = paymentGateway.verifySignature(
                    request.getRazorpayOrderId(),
                    request.getRazorpayPaymentId(),
                    request.getRazorpaySignature());

            if (!signatureValid) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Invalid payment signature");
            }
        }

        PaymentGateway.GatewayPayment gatewayPayment;
        gatewayPayment = paymentGateway.fetchPayment(request.getRazorpayPaymentId());

        if (!request.getRazorpayPaymentId().equals(gatewayPayment.id())
                || !request.getRazorpayOrderId().equals(gatewayPayment.orderId())
                || gatewayPayment.amountInPaise() != toAmountInPaise(payment.getAmount())
                || !payment.getCurrency().equals(gatewayPayment.currency())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Razorpay payment does not match this order");
        }

        if (PaymentStatus.SUCCESS.name().equals(payment.getPaymentStatus())) {
            if (request.getRazorpayPaymentId().equals(payment.getRazorpayPaymentId())) {
                return toStatusResponse(payment);
            }
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Payment was already completed with another payment");
        }
        if (!PaymentStatus.PENDING.name().equals(payment.getPaymentStatus())
                && !PaymentStatus.FAILED.name().equals(payment.getPaymentStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Payment is not pending");
        }

        Orders order = payment.getOrder();
        if ("captured".equalsIgnoreCase(gatewayPayment.status())) {
            if (!"PENDING_PAYMENT".equals(order.getOrderStatus())
                    && !"PAYMENT_FAILED".equals(order.getOrderStatus())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Order is not awaiting payment");
            }

            payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
            payment.setPaymentStatus(PaymentStatus.SUCCESS.name());
            paymentRepository.save(payment);

            order.setOrderStatus("PAID");
            orderRepository.save(order);
            trackingService.confirmOrderTracking(order);
            metalAllocationService.allocatePaidOrder(order.getOrderReference());
        } else if ("failed".equalsIgnoreCase(gatewayPayment.status())) {
            if ("PAID".equals(order.getOrderStatus())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Order has already been paid");
            }

            payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
            payment.setPaymentStatus(PaymentStatus.FAILED.name());
            paymentRepository.save(payment);

            order.setOrderStatus("PAYMENT_FAILED");
            orderRepository.save(order);
        } else {
            payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
            paymentRepository.save(payment);
        }

        return toStatusResponse(payment);
    }

    @Transactional
    public PaymentStatusResponse getPaymentStatus(String orderReference) {
        Orders order = getCustomerOrder(orderReference);
        Payment payment = paymentRepository
                .findTopByOrder_OrderReferenceOrderByCreatedAtDesc(order.getOrderReference())
                .orElse(null);

        if (payment == null) {
            return PaymentStatusResponse.builder()
                    .paymentStatus(PaymentStatus.NOT_INITIATED.name())
                    .paymentMethod(order.getPaymentMethod())
                    .orderReference(order.getOrderReference())
                    .allocationStatus(order.getAllocationStatus())
                    .build();
        }

        return toStatusResponse(payment);
    }

    private Orders getCustomerOrder(String orderReference) {
        String username = authenticatedUser.getUsername();
        return orderRepository.findByOrderReference(orderReference.trim())
                .filter(order -> username.equals(order.getCustomerUsername()))
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    private Payment getCustomerPayment(Long id) {
        String username = authenticatedUser.getUsername();
        return paymentRepository.findById(id)
                .filter(payment ->
                        username.equals(payment.getOrder().getCustomerUsername()))
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
    }

    private String normalizeCrudStatus(String status) {
        if (status == null || status.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Payment status is required");
        }

        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if ("FAILURE".equals(normalized)) {
            normalized = PaymentStatus.FAILED.name();
        }

        if (!PaymentStatus.PAID.name().equals(normalized)
                && !PaymentStatus.SUCCESS.name().equals(normalized)
                && !PaymentStatus.FAILED.name().equals(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment status must be PAID, SUCCESS, or FAILED");
        }
        return normalized;
    }

    private String normalizePaymentMethod(
            String requestedMethod,
            String orderMethod) {
        String method = requestedMethod == null || requestedMethod.isBlank()
                ? orderMethod
                : requestedMethod;

        if (method == null || method.isBlank()
                || "NOT_INITIATED".equalsIgnoreCase(method)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Payment method is required");
        }
        return method.trim().toUpperCase(Locale.ROOT);
    }

    private void syncOrderStatus(Orders order, String paymentStatus) {
        String orderStatus = PaymentStatus.FAILED.name().equals(paymentStatus)
                ? "PAYMENT_FAILED"
                : "PAID";
        if (!orderStatus.equals(order.getOrderStatus())) {
            order.setOrderStatus(orderStatus);
            orderRepository.save(order);
        }
    }

    private int toAmountInPaise(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Order amount must be greater than zero");
        }
        try {
            return amount.movePointRight(2)
                    .setScale(0, RoundingMode.UNNECESSARY)
                    .intValueExact();
        } catch (ArithmeticException exception) {
            throw new IllegalStateException(
                    "Order amount cannot be represented in paise", exception);
        }
    }

    private PaymentResponse toPaymentResponse(Payment payment) {
        return PaymentResponse.builder()
                .razorpayOrderId(payment.getRazorpayOrderId())
                .razorpayKey(paymentGateway.getKeyId())
                .orderReference(payment.getOrder().getOrderReference())
                .amount(toAmountInPaise(payment.getAmount()))
                .currency(payment.getCurrency())
                .build();
    }

    private PaymentStatusResponse toStatusResponse(Payment payment) {
        return PaymentStatusResponse.builder()
                .paymentStatus(payment.getPaymentStatus())
                .paymentMethod(payment.getPaymentMethod())
                .orderReference(payment.getOrder().getOrderReference())
                .razorpayPaymentId(payment.getRazorpayPaymentId())
                .allocationStatus(payment.getOrder().getAllocationStatus())
                .build();
    }

    private PaymentCrudResponse toCrudResponse(Payment payment) {
        return PaymentCrudResponse.builder()
                .id(payment.getId())
                .orderReference(payment.getOrder().getOrderReference())
                .paymentMethod(payment.getPaymentMethod())
                .paymentStatus(payment.getPaymentStatus())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .createdAt(payment.getCreatedAt())
                .build();
    }
}
