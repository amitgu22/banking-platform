package com.bank.fraud.service;

import com.bank.fraud.dto.FraudEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class FraudProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public FraudProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(FraudEvent event) {
        kafkaTemplate.send("fraud-events", event);
    }
}
