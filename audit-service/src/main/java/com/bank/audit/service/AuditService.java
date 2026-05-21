package com.bank.audit.service;

import com.bank.audit.dto.PaymentEvent;
import com.bank.audit.entity.AuditRecord;
import com.bank.audit.repository.AuditRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final ObjectMapper objectMapper;
    private final AuditRecordRepository repository;

    public AuditService(ObjectMapper objectMapper,
                        AuditRecordRepository repository) {
        this.objectMapper = objectMapper;
        this.repository = repository;
    }

    @KafkaListener(topics = "payment-events", groupId = "audit-group")
    public void audit(ConsumerRecord<String, String> record) throws Exception {
        PaymentEvent event = objectMapper.readValue(record.value(), PaymentEvent.class);
        AuditRecord audit = new AuditRecord();
        audit.setTransactionId(event.getTransactionId());
        audit.setFromAccountId(event.getFromAccountId());
        audit.setToAccountId(event.getToAccountId());
        audit.setAmount(event.getAmount());
        audit.setStatus(event.getStatus());
        repository.save(audit);
        log.info("Audit saved for transaction {}", event.getTransactionId());
    }
}
