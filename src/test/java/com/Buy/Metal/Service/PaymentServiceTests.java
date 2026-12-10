package com.Buy.Metal.Service;

import com.Buy.Metal.Dto.PaymentVerifyRequest;
import com.Buy.Metal.Dto.PaymentCreateRequest;
import com.Buy.Metal.Dto.PaymentUpdateRequest;
import com.Buy.Metal.Enum.PaymentStatus;
import com.Buy.Metal.Repository.OrderRepository;
import com.Buy.Metal.Repository.PaymentRepository;
import com.Buy.Metal.Security.AuthenticatedUser;
import com.Buy.Metal.entity.Orders;
import com.Buy.Metal.entity.Payment;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentServiceTests {

    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final PaymentRepository paymentRepository = mock(PaymentRepository.class);
    private final AuthenticatedUser authenticatedUser = mock(AuthenticatedUser.class);
    private final PaymentGateway paymentGateway = mock(PaymentGateway.class);
    private final TrackingService trackingService = mock(TrackingService.class);
    private final MetalAllocationService metalAllocationService =
            mock(MetalAllocationService.class);
    private final PaymentService paymentService = new PaymentService(
            orderRepository,
            paymentRepository,
            authenticatedUser,
            paymentGateway,
            trackingService,
            metalAllocationService);

    @Test
    void createsRazorpayOrderInPaiseAndPersistsPendingPayment() {
        Orders order = pendingOrder();
        when(authenticatedUser.getUsername()).thenReturn("alice");
        when(orderRepository.findByOrderReference("MET-42")).thenReturn(Optional.of(order));
        when(paymentRepository.findTopByOrder_OrderReferenceOrderByCreatedAtDesc("MET-42"))
                .thenReturn(Optional.empty());
        when(paymentGateway.createOrder(12345, "INR", "MET-42")).thenReturn("rp-order-42");
        when(paymentGateway.getKeyId()).thenReturn("public-key");
        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = paymentService.createPayment("MET-42");

        assertEquals("rp-order-42", response.getRazorpayOrderId());
        assertEquals(12345, response.getAmount());
        assertEquals("INR", response.getCurrency());
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void verifiesSignatureAndMarksOrderPaid() {
        Orders order = pendingOrder();
        Payment payment = Payment.builder()
                .order(order)
                .razorpayOrderId("rp-order-42")
                .paymentStatus(PaymentStatus.PENDING.name())
                .paymentMethod("UPI")
                .amount(new BigDecimal("123.45"))
                .currency("INR")
                .build();
        PaymentVerifyRequest request = new PaymentVerifyRequest(
                "rp-order-42", "rp-payment-42", "valid-signature");
        when(authenticatedUser.getUsername()).thenReturn("alice");
        when(paymentRepository.findByRazorpayOrderId("rp-order-42"))
                .thenReturn(Optional.of(payment));
        when(paymentGateway.verifySignature(
                "rp-order-42", "rp-payment-42", "valid-signature")).thenReturn(true);
        when(paymentGateway.fetchPayment("rp-payment-42")).thenReturn(
                new PaymentGateway.GatewayPayment(
                        "rp-payment-42", "rp-order-42", "captured", 12345, "INR"));
        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(orderRepository.save(any(Orders.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = paymentService.verifyPayment(request);

        assertEquals(PaymentStatus.SUCCESS.name(), response.getPaymentStatus());
        assertEquals("rp-payment-42", response.getRazorpayPaymentId());
        assertEquals("PAID", order.getOrderStatus());
        verify(trackingService).confirmOrderTracking(order);
        verify(metalAllocationService).allocatePaidOrder("MET-42");
    }

    @Test
    void marksOrderPaymentFailedWhenGatewayReportsFailure() {
        Orders order = pendingOrder();
        Payment payment = Payment.builder()
                .order(order)
                .razorpayOrderId("rp-order-42")
                .paymentStatus(PaymentStatus.PENDING.name())
                .paymentMethod("UPI")
                .amount(new BigDecimal("123.45"))
                .currency("INR")
                .build();
        PaymentVerifyRequest request = new PaymentVerifyRequest(
                "rp-order-42", "rp-payment-42", null);
        when(authenticatedUser.getUsername()).thenReturn("alice");
        when(paymentRepository.findByRazorpayOrderId("rp-order-42"))
                .thenReturn(Optional.of(payment));
        when(paymentGateway.fetchPayment("rp-payment-42")).thenReturn(
                new PaymentGateway.GatewayPayment(
                        "rp-payment-42", "rp-order-42", "failed", 12345, "INR"));
        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(orderRepository.save(any(Orders.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = paymentService.verifyPayment(request);

        assertEquals(PaymentStatus.FAILED.name(), response.getPaymentStatus());
        assertEquals("PAYMENT_FAILED", order.getOrderStatus());
        verify(paymentGateway, never())
                .verifySignature("rp-order-42", "rp-payment-42", null);
        verify(trackingService, never()).confirmOrderTracking(any(Orders.class));
    }

    @Test
    void rejectsInvalidSignatureWithoutMarkingOrderPaid() {
        Orders order = pendingOrder();
        Payment payment = Payment.builder()
                .order(order)
                .razorpayOrderId("rp-order-42")
                .paymentStatus(PaymentStatus.PENDING.name())
                .paymentMethod("UPI")
                .amount(new BigDecimal("123.45"))
                .currency("INR")
                .build();
        PaymentVerifyRequest request = new PaymentVerifyRequest(
                "rp-order-42", "rp-payment-42", "invalid-signature");
        when(authenticatedUser.getUsername()).thenReturn("alice");
        when(paymentRepository.findByRazorpayOrderId("rp-order-42"))
                .thenReturn(Optional.of(payment));
        when(paymentGateway.verifySignature(
                "rp-order-42", "rp-payment-42", "invalid-signature")).thenReturn(false);

        assertThrows(ResponseStatusException.class, () -> paymentService.verifyPayment(request));

        assertEquals("PENDING_PAYMENT", order.getOrderStatus());
        verify(paymentRepository, never()).save(any(Payment.class));
        verify(orderRepository, never()).save(any(Orders.class));
    }

    @Test
    void createsCrudPaymentWithPaidStatus() {
        Orders order = pendingOrder();
        PaymentCreateRequest request = new PaymentCreateRequest();
        request.setOrderReference("MET-42");
        request.setPaymentStatus("paid");
        request.setPaymentMethod("UPI");

        when(authenticatedUser.getUsername()).thenReturn("alice");
        when(orderRepository.findByOrderReference("MET-42"))
                .thenReturn(Optional.of(order));
        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> {
                    Payment payment = invocation.getArgument(0);
                    payment.setId(7L);
                    return payment;
                });
        when(orderRepository.save(any(Orders.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = paymentService.createCrudPayment(request);

        assertEquals(7L, response.getId());
        assertEquals(PaymentStatus.PAID.name(), response.getPaymentStatus());
        assertEquals("PAID", order.getOrderStatus());
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void updatesCrudPaymentFailureStatus() {
        Orders order = pendingOrder();
        Payment payment = Payment.builder()
                .id(7L)
                .order(order)
                .paymentMethod("UPI")
                .paymentStatus(PaymentStatus.PENDING.name())
                .amount(new BigDecimal("123.45"))
                .currency("INR")
                .build();
        PaymentUpdateRequest request = new PaymentUpdateRequest();
        request.setPaymentStatus("failure");

        when(authenticatedUser.getUsername()).thenReturn("alice");
        when(paymentRepository.findById(7L)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(orderRepository.save(any(Orders.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = paymentService.updateCrudPayment(7L, request);

        assertEquals(PaymentStatus.FAILED.name(), response.getPaymentStatus());
        assertEquals("PAYMENT_FAILED", order.getOrderStatus());
    }

    @Test
    void returnsOnlyAuthenticatedCustomersCrudPayments() {
        Orders order = pendingOrder();
        Payment payment = Payment.builder()
                .id(7L)
                .order(order)
                .paymentMethod("UPI")
                .paymentStatus(PaymentStatus.SUCCESS.name())
                .amount(new BigDecimal("123.45"))
                .currency("INR")
                .build();

        when(authenticatedUser.getUsername()).thenReturn("alice");
        when(paymentRepository.findByOrder_CustomerUsernameOrderByCreatedAtDesc("alice"))
                .thenReturn(List.of(payment));

        var payments = paymentService.getCrudPayments();

        assertEquals(1, payments.size());
        assertEquals(PaymentStatus.SUCCESS.name(), payments.get(0).getPaymentStatus());
    }

    @Test
    void deletesAuthenticatedCustomersCrudPayment() {
        Orders order = pendingOrder();
        Payment payment = Payment.builder()
                .id(7L)
                .order(order)
                .paymentMethod("UPI")
                .paymentStatus(PaymentStatus.PAID.name())
                .amount(new BigDecimal("123.45"))
                .currency("INR")
                .build();

        when(authenticatedUser.getUsername()).thenReturn("alice");
        when(paymentRepository.findById(7L)).thenReturn(Optional.of(payment));

        paymentService.deleteCrudPayment(7L);

        verify(paymentRepository).delete(payment);
    }

    private Orders pendingOrder() {
        return Orders.builder()
                .orderReference("MET-42")
                .customerUsername("alice")
                .orderStatus("PENDING_PAYMENT")
                .paymentMethod("UPI")
                .totalAmount(new BigDecimal("123.45"))
                .build();
    }
}
