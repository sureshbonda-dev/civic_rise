package com.civicrise.report.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import com.civicrise.report.model.Report;

@Component
public class ReportEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(ReportEventPublisher.class);
    private static final String EXCHANGE_NAME = "civicrise.events";
    private final RabbitTemplate rabbitTemplate;

    public ReportEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishReportCreated(Report report) {
        publish("report.created", "REPORT_CREATED", report);
    }

    public void publishReportStatusChanged(Report report) {
        publish("report.status.changed", "REPORT_STATUS_CHANGED", report);
    }

    private void publish(String routingKey, String eventType, Report report) {
        ReportEvent event = new ReportEvent(
                eventType,
                report.id(),
                report.reporterId(),
                report.category().name(),
                report.status().name(),
                report.updatedAt(),
                report.primaryReportId()
        );

        try {
            rabbitTemplate.convertAndSend(EXCHANGE_NAME, routingKey, event);
        } catch (AmqpException exception) {
            log.warn("Report {} was saved, but event {} could not be published",
                    report.id(), routingKey, exception);
        }
    }
}
