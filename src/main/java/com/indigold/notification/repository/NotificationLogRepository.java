package com.indigold.notification.repository;

import com.indigold.notification.entity.NotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {
    List<NotificationLog> findByRecipientIdOrderByTimestampDesc(Long recipientId);
}
