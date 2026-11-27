package com.civicrise.notification.service;

import java.time.Instant;

import com.civicrise.notification.messaging.IncomingEvent;
import com.civicrise.notification.model.Notification;
import com.civicrise.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private final NotificationRepository repo;

    public NotificationService(NotificationRepository repo) {
        this.repo = repo;
    }

    public void consume(IncomingEvent event) {
        if (event == null || event.reportId() == null
                || event.reporterId() == null || event.reporterId().isBlank()) return;

        String status = event.status() != null ? event.status() : event.reportStatus();
        String key = "REPORT_ESCALATED".equals(event.eventType())
                ? event.eventType() + ":" + event.reportId() + ":" + event.escalationLevel()
                : event.eventType() + ":" + event.reportId() + ":" + status + ":" + event.occurredAt();

        if (repo.existsBySourceEventKey(key)) return;

        String title;
        String message;
        if ("REPORT_CREATED".equals(event.eventType()) && event.primaryReportId() != null) {
            title = "Similar report linked";
            message = "Your report was linked to an existing primary issue so the city can track this shared problem together.";
        } else if ("REPORT_CREATED".equals(event.eventType())) {
            title = "Report received";
            message = "Your civic issue report was submitted successfully.";
        } else if ("REPORT_STATUS_CHANGED".equals(event.eventType())) {
            title = "Report status updated";
            message = "Your report status is now " + status + ".";
        } else if ("REPORT_ESCALATED".equals(event.eventType())) {
            title = "Report escalated";
            message = "Your overdue report was escalated to " + event.escalatedTo() + ".";
        } else {
            return;
        }

        repo.save(new Notification(
                null, key, event.reporterId(), event.reportId(), event.eventType(),
                title, message, false, Instant.now()));
    }

    public java.util.List<Notification> forUser(String userId) {
        return repo.findByRecipientIdOrderByCreatedAtDesc(userId);
    }

    public long unreadCount(String userId) {
        return repo.countByRecipientIdAndReadFalse(userId);
    }

    public Notification markRead(String id, String userId) {
        Notification notification = repo.findByIdAndRecipientId(id, userId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Notification not found."));
        if (notification.read()) return notification;
        return repo.save(new Notification(
                notification.id(),
                notification.sourceEventKey(),
                notification.recipientId(),
                notification.reportId(),
                notification.type(),
                notification.title(),
                notification.message(),
                true,
                notification.createdAt()));
    }
}
