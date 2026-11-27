package com.civicrise.sla.messaging;
import java.time.Instant;
public record EscalationEvent(String eventType,String reportId,String reporterId,String category,String reportStatus,
 Instant dueAt,Instant escalatedAt,int escalationLevel,String escalatedTo){}
