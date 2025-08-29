package org.example.paymentservice.kafka;

import lombok.extern.slf4j.Slf4j;
import org.example.paymentservice.entity.PaymentMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class PaymentProducer {
    private final String paymentsTopic;
    private final KafkaTemplate<String, PaymentMessage> kafkaTemplate;

    public PaymentProducer(@Value("${PAYMENTS_TOPIC}") String paymentsTopic,
                           KafkaTemplate<String, PaymentMessage> kafkaTemplate) {
        this.paymentsTopic = paymentsTopic;
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendPaymentMessage(PaymentMessage paymentMessage) {
        kafkaTemplate.send(paymentsTopic, paymentMessage).whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to send payment message with id {} to Kafka. Reason: {}",
                        paymentMessage.getPaymentId(), ex.getMessage());
            } else {
                log.info("Payment message with payment id {} sent to Kafka successfully.",
                        paymentMessage.getPaymentId());
            }
        });
    }
}
