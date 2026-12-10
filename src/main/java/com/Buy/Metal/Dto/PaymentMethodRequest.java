package com.Buy.Metal.Dto;

import com.Buy.Metal.Enum.PaymentMethod;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentMethodRequest {
    private PaymentMethod paymentMethod;
}
