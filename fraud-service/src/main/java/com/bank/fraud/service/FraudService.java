package com.bank.fraud.service;

import com.bank.fraud.dto.FraudEvent;
import com.bank.fraud.dto.PaymentEvent;
import com.bank.fraud.entity.FraudRecord;
import com.bank.fraud.repository.FraudRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class FraudService {

    private final ObjectMapper objectMapper;
    private final FraudProducer producer;
    private final FraudRecordRepository repository;

    public FraudService(ObjectMapper objectMapper,
                        FraudProducer producer,
                        FraudRecordRepository repository) {
        this.objectMapper = objectMapper;
        this.producer = producer;
        this.repository = repository;
    }

    @KafkaListener(topics = "payment-events", groupId = "fraud-group")
    public void consume(ConsumerRecord<String, String> record) throws Exception {
        PaymentEvent event = objectMapper.readValue(record.value(), PaymentEvent.class);
        boolean suspicious = event.getAmount().compareTo(new java.math.BigDecimal("100000")) > 0;

        FraudEvent fraudEvent = new FraudEvent();
        fraudEvent.setTransactionId(event.getTransactionId());
        fraudEvent.setFraudStatus(suspicious ? "REVIEW" : "CLEAR");

        FraudRecord recordEntity = new FraudRecord();
        recordEntity.setTransactionId(event.getTransactionId());
        recordEntity.setFraudStatus(fraudEvent.getFraudStatus());
        repository.save(recordEntity);

        producer.publish(fraudEvent);
    }
}
