package org.example.paymentservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class TopicsConfig {
    private final String paymentsTopic;
    private final String deadOrdersTopic;

    public TopicsConfig(@Value("${PAYMENTS_TOPIC}") String paymentsTopic,
                        @Value("${DEAD_ORDERS_TOPIC}") String deadOrdersTopic) {
        this.paymentsTopic = paymentsTopic;
        this.deadOrdersTopic = deadOrdersTopic;
    }

    @Bean
    public NewTopic createPaymentsTopic() {
        return TopicBuilder.name(paymentsTopic).build();
    }

    @Bean
    public NewTopic createDeadOrdersTopic() {
        return TopicBuilder.name(deadOrdersTopic).build();
    }
}
