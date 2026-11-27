package com.civicrise.notification.model;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
@Document(collection="notifications")
public record Notification(@Id String id,@Indexed(unique=true) String sourceEventKey,
 String recipientId,String reportId,String type,String title,String message,boolean read,Instant createdAt){}
