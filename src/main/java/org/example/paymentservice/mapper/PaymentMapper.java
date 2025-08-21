package org.example.paymentservice.mapper;

import org.example.paymentservice.dto.PaymentRequest;
import org.example.paymentservice.dto.PaymentResponse;
import org.example.paymentservice.entity.OrderMessage;
import org.example.paymentservice.entity.Payment;
import org.example.paymentservice.entity.PaymentMessage;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface PaymentMapper {
    Payment toEntity(PaymentRequest paymentRequest);
    PaymentResponse toResponse(Payment payment);
    PaymentRequest toRequest(OrderMessage orderMessage);

    @Mapping(source = "payment.id", target = "paymentId")
    @Mapping(source = "payment.status", target = "paymentStatus")
    PaymentMessage toMessage(Payment payment);
}
