package com.civicrise.sla.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import com.civicrise.sla.messaging.EscalationPublisher;
import com.civicrise.sla.messaging.ReportEvent;
import com.civicrise.sla.model.SlaRecord;
import com.civicrise.sla.repository.SlaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SlaServiceTest {
    @Mock private SlaRepository records;
    @Mock private EscalationPublisher publisher;

    private SlaService slaService;

    @BeforeEach
    void setUp() {
        slaService = new SlaService(records, publisher, 24);
    }

    @Test
    void createsCategoryDeadlineWhenPrimaryReportArrives() {
        Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
        when(records.save(any(SlaRecord.class))).thenAnswer(call -> call.getArgument(0));

        slaService.created(new ReportEvent("REPORT_CREATED", "report-1", "citizen-1", "STREETLIGHT",
                "SUBMITTED", createdAt, null));

        ArgumentCaptor<SlaRecord> saved = ArgumentCaptor.forClass(SlaRecord.class);
        verify(records).save(saved.capture());
        assertEquals(createdAt.plusSeconds(48 * 60 * 60), saved.getValue().dueAt());
        assertEquals(SlaRecord.State.ACTIVE, saved.getValue().state());
    }

    @Test
    void escalatesOverdueSlaToFirstAuthorityAndPersistsNewLevel() {
        Instant now = Instant.now();
        SlaRecord overdue = new SlaRecord("sla-1", "report-1", "citizen-1", "POTHOLE",
                "UNDER_REVIEW", now.minusSeconds(10 * 24 * 60 * 60), now.minusSeconds(60),
                SlaRecord.State.ACTIVE, 0, null, null, null);
        when(records.findByStateIn(List.of(SlaRecord.State.ACTIVE, SlaRecord.State.OVERDUE)))
                .thenReturn(List.of(overdue));
        when(publisher.publish(any(SlaRecord.class))).thenReturn(true);
        when(records.save(any(SlaRecord.class))).thenAnswer(call -> call.getArgument(0));

        slaService.scan();

        ArgumentCaptor<SlaRecord> saved = ArgumentCaptor.forClass(SlaRecord.class);
        verify(records).save(saved.capture());
        assertEquals(1, saved.getValue().escalationLevel());
        assertEquals("DEPARTMENT_SUPERVISOR", saved.getValue().escalatedTo());
        assertEquals(SlaRecord.State.OVERDUE, saved.getValue().state());
        verify(publisher).publish(saved.getValue());
    }

    @Test
    void doesNotPersistEscalationWhenMessageCannotBePublished() {
        Instant now = Instant.now();
        SlaRecord overdue = new SlaRecord("sla-1", "report-1", "citizen-1", "POTHOLE",
                "UNDER_REVIEW", now.minusSeconds(10 * 24 * 60 * 60), now.minusSeconds(60),
                SlaRecord.State.ACTIVE, 0, null, null, null);
        when(records.findByStateIn(List.of(SlaRecord.State.ACTIVE, SlaRecord.State.OVERDUE)))
                .thenReturn(List.of(overdue));
        when(publisher.publish(any(SlaRecord.class))).thenReturn(false);

        slaService.scan();

        verify(records, never()).save(any(SlaRecord.class));
    }
}
