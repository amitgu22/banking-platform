package com.bank.notification.repository;

import com.bank.notification.entity.NotificationRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface NotificationRecordRepository extends MongoRepository<NotificationRecord, String> {
}
