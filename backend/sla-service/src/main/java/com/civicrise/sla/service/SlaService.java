package com.civicrise.sla.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.civicrise.sla.messaging.EscalationPublisher;
import com.civicrise.sla.messaging.ReportEvent;
import com.civicrise.sla.model.SlaRecord;
import com.civicrise.sla.repository.SlaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class SlaService {
    private static final Logger log = LoggerFactory.getLogger(SlaService.class);
    private static final List<String> DONE =
            List.of("AWAITING_CITIZEN_CONFIRMATION", "RESOLVED", "REJECTED");

    private final SlaRepository repo;
    private final EscalationPublisher publisher;
    private final long repeatHours;

    public SlaService(
            SlaRepository repo,
            EscalationPublisher publisher,
            @Value("${app.sla.escalation-repeat-hours:24}") long repeatHours) {
        this.repo = repo;
        this.publisher = publisher;
        this.repeatHours = repeatHours;
    }

    public void created(ReportEvent event) {
        if (event.primaryReportId() != null) {
            log.info("Skipping duplicate report {} for SLA; primary issue is {}",
                    event.reportId(), event.primaryReportId());
            return;
        }
        if (repo.findByReportId(event.reportId()).isPresent()) return;

        Instant createdAt = event.occurredAt() == null ? Instant.now() : event.occurredAt();
        var record = new SlaRecord(
                null,
                event.reportId(),
                event.reporterId(),
                event.category(),
                event.status(),
                createdAt,
                dueAt(event.category(), createdAt),
                SlaRecord.State.ACTIVE,
                0,
                null,
                null,
                null
        );
        repo.save(record);
        log.info("Created SLA for {} due {}", record.reportId(), record.dueAt());
    }

    public void statusChanged(ReportEvent event) {
        if (event.primaryReportId() != null) return;

        Instant changedAt = event.occurredAt() == null ? Instant.now() : event.occurredAt();
        var record = repo.findByReportId(event.reportId()).orElseGet(() ->
                new SlaRecord(
                        null,
                        event.reportId(),
                        event.reporterId(),
                        event.category(),
                        event.status(),
                        changedAt,
                        dueAt(event.category(), changedAt),
                        SlaRecord.State.ACTIVE,
                        0,
                        null,
                        null,
                        null
                ));

        if (DONE.contains(event.status())) {
            record = record.complete(event.status(), changedAt);
        } else if ("REOPENED".equals(event.status())) {
            record = record.reopen(event.status(), changedAt, dueAt(record.category(), changedAt));
        } else {
            record = record.withStatus(event.status());
        }
        repo.save(record);
        log.info("Updated SLA for {} to {}", record.reportId(), record.state());
    }

    @Scheduled(fixedDelayString = "${app.sla.scan-interval-ms:60000}")
    public void scan() {
        Instant now = Instant.now();
        for (var record : repo.findByStateIn(List.of(SlaRecord.State.ACTIVE, SlaRecord.State.OVERDUE))) {
            if (record.dueAt().isAfter(now) || record.escalationLevel() >= 3) continue;
            if (record.lastEscalatedAt() != null
                    && record.lastEscalatedAt().plus(repeatHours, ChronoUnit.HOURS).isAfter(now)) continue;

            int nextLevel = record.escalationLevel() + 1;
            var escalated = record.escalate(nextLevel, authority(nextLevel), now);
            if (publisher.publish(escalated)) {
                repo.save(escalated);
                log.warn("Report {} escalated to level {} {}",
                        escalated.reportId(), nextLevel, escalated.escalatedTo());
            }
        }
    }

    private Instant dueAt(String category, Instant from) {
        long hours = switch (category == null ? "OTHER" : category.toUpperCase()) {
            case "POTHOLE" -> 72;
            case "STREETLIGHT" -> 48;
            case "WASTE", "DRAINAGE" -> 24;
            default -> 120;
        };
        return from.plus(hours, ChronoUnit.HOURS);
    }

    private String authority(int level) {
        return switch (level) {
            case 1 -> "DEPARTMENT_SUPERVISOR";
            case 2 -> "MUNICIPAL_OFFICER";
            default -> "CITY_COMMISSIONER";
        };
    }
}
