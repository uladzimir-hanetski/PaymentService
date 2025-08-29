package org.example.paymentservice.dto;

import lombok.Data;
import org.example.paymentservice.entity.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;

@Data
public class PaymentResponse {
    private String id;
    private String orderId;
    private String userId;
    private PaymentStatus status;
    private Instant timestamp;
    private BigDecimal paymentAmount;
}
