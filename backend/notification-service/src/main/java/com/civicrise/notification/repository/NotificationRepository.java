package com.civicrise.notification.repository;
import java.util.List;
import java.util.Optional;
import com.civicrise.notification.model.Notification;
import org.springframework.data.mongodb.repository.MongoRepository;
public interface NotificationRepository extends MongoRepository<Notification,String>{
 List<Notification> findByRecipientIdOrderByCreatedAtDesc(String recipientId);
 long countByRecipientIdAndReadFalse(String recipientId);
 boolean existsBySourceEventKey(String sourceEventKey);
 Optional<Notification> findByIdAndRecipientId(String id,String recipientId);
}
