package com.bank.fraud.repository;

import com.bank.fraud.entity.FraudRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FraudRecordRepository extends JpaRepository<FraudRecord, Long> {
}
