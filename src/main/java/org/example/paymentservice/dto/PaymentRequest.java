package org.example.paymentservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import org.example.paymentservice.entity.PaymentStatus;
import org.hibernate.validator.constraints.UUID;
import java.math.BigDecimal;

@Data
public class PaymentRequest {
    @NotNull(message = "Order id cannot be null")
    @UUID(message = "Order id should have UUID format")
    private String orderId;

    @NotNull(message = "User id cannot be null")
    @UUID(message = "User id should have UUID format")
    private String userId;

    @NotNull(message = "Status cannot be null")
    private PaymentStatus status;

    @Positive(message = "Payment amount should be positive")
    @NotNull(message = "Payment amount cannot be null")
    private BigDecimal paymentAmount;
}
