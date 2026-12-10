package com.Buy.Metal.Service;

public interface PaymentGateway {

    record GatewayPayment(
            String id,
            String orderId,
            String status,
            int amountInPaise,
            String currency
    ) {
    }

    String createOrder(int amountInPaise, String currency, String receipt);

    boolean verifySignature(String orderId, String paymentId, String signature);

    GatewayPayment fetchPayment(String paymentId);

    String getKeyId();
}
