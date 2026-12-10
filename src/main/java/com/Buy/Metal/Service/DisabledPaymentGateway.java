package com.Buy.Metal.Service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class DisabledPaymentGateway implements PaymentGateway {

    @Override
    public String createOrder(int amountInPaise, String currency, String receipt) {
        throw disabled();
    }

    @Override
    public boolean verifySignature(String orderId, String paymentId, String signature) {
        throw disabled();
    }

    @Override
    public GatewayPayment fetchPayment(String paymentId) {
        throw disabled();
    }

    @Override
    public String getKeyId() {
        return "";
    }

    private ResponseStatusException disabled() {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Payment gateway is temporarily disabled");
    }
}
