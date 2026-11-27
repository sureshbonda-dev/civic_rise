package com.civicrise.notification.messaging;

import java.time.Instant;

public record IncomingEvent(
        String eventType,
        String reportId,
        String reporterId,
        String category,
        String status,
        Instant occurredAt,
        String reportStatus,
        Instant dueAt,
        Instant escalatedAt,
        int escalationLevel,
        String escalatedTo,
        String primaryReportId
) {
}
