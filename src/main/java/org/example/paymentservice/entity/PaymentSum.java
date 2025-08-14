package org.example.paymentservice.entity;

import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
public class PaymentSum {
    private BigDecimal total;
}
