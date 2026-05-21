package com.bank.audit.repository;

import com.bank.audit.entity.AuditRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AuditRecordRepository extends MongoRepository<AuditRecord, String> {
}
