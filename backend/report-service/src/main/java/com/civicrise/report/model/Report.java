package com.civicrise.report.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "reports")
public record Report(
        @Id String id,
        String reporterId,
        String title,
        ReportCategory category,
        String description,
        double latitude,
        double longitude,
        String photoUrl,
        ReportStatus status,
        Instant createdAt,
        Instant updatedAt,
        String primaryReportId,
        Integer supportCount
) {
    public Report {
        // Older MongoDB records predate this field, so Spring Data supplies null.
        // Treat those existing records as a single-reporter issue.
        supportCount = supportCount == null ? 1 : Math.max(supportCount, 1);
    }

    public Report withStatus(ReportStatus newStatus) {
        return new Report(
                id, reporterId, title, category, description, latitude, longitude,
                photoUrl, newStatus, createdAt, Instant.now(), primaryReportId, supportCount
        );
    }

    public Report withSupportCount(int count) {
        return new Report(
                id, reporterId, title, category, description, latitude, longitude,
                photoUrl, status, createdAt, updatedAt, primaryReportId, count
        );
    }
}
