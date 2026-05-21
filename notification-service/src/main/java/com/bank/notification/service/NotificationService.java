package com.bank.notification.service;

import com.bank.notification.dto.FraudEvent;
import com.bank.notification.entity.NotificationRecord;
import com.bank.notification.repository.NotificationRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final ObjectMapper objectMapper;
    private final NotificationRecordRepository repository;

    public NotificationService(ObjectMapper objectMapper,
                               NotificationRecordRepository repository) {
        this.objectMapper = objectMapper;
        this.repository = repository;
    }

    @KafkaListener(topics = "fraud-events", groupId = "notification-group")
    public void notify(ConsumerRecord<String, String> record) throws Exception {
        FraudEvent event = objectMapper.readValue(record.value(), FraudEvent.class);
        String message = String.format("Notification sent for transaction %s with status %s", event.getTransactionId(), event.getFraudStatus());
        log.info(message);

        NotificationRecord notification = new NotificationRecord();
        notification.setTransactionId(event.getTransactionId());
        notification.setFraudStatus(event.getFraudStatus());
        notification.setMessage(message);
        repository.save(notification);
    }
}
