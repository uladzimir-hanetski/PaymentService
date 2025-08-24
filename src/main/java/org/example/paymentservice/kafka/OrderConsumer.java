package org.example.paymentservice.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.paymentservice.dto.PaymentRequest;
import org.example.paymentservice.entity.OrderMessage;
import org.example.paymentservice.entity.PaymentStatus;
import org.example.paymentservice.mapper.PaymentMapper;
import org.example.paymentservice.repository.PaymentRepository;
import org.example.paymentservice.service.PaymentService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderConsumer {
    private final PaymentService paymentService;
    private final PaymentRepository paymentRepository;
    private final PaymentMapper paymentMapper;

    @KafkaListener(topics = "orders", groupId = "orders1")
    public void consumeOrderMessage(OrderMessage orderMessage) {
        if (paymentRepository.existsByOrderId(orderMessage.getOrderId().toString())) {
            log.warn("Order message with order id {} already processed. Skipping order processing.",
                    orderMessage.getOrderId());
            return;
        }

        PaymentRequest paymentRequest = paymentMapper.toRequest(orderMessage);
        paymentRequest.setStatus(PaymentStatus.CREATED);
        paymentService.createPayment(paymentRequest);
    }
}
