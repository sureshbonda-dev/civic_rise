package com.civicrise.report.messaging;

import java.time.Instant;

public record ReportEvent(
        String eventType,
        String reportId,
        String reporterId,
        String category,
        String status,
        Instant occurredAt,
        String primaryReportId
) {
}
