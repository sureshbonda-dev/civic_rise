package com.civicrise.report.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import com.civicrise.report.dto.CitizenResolutionAction;
import com.civicrise.report.dto.CreateReportRequest;
import com.civicrise.report.messaging.ReportEventPublisher;
import com.civicrise.report.model.Report;
import com.civicrise.report.model.ReportCategory;
import com.civicrise.report.model.ReportStatus;
import com.civicrise.report.repository.ReportRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");

    @Mock private ReportRepository reports;
    @Mock private ReportEventPublisher events;

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        reportService = new ReportService(reports, events, new DuplicateReportMatcher(reports, 75));
    }

    @Test
    void submitsNewReportAsPrimaryAndPublishesCreatedEvent() {
        when(reports.findByPrimaryReportIdIsNullAndCategoryAndStatusNotIn(
                eq(ReportCategory.POTHOLE), anyCollection())).thenReturn(List.of());
        when(reports.save(any(Report.class))).thenAnswer(call -> call.getArgument(0));

        Report created = reportService.create(request("citizen-1", 17.3850, 78.4867,
                ReportCategory.POTHOLE), "citizen-1");

        assertEquals("citizen-1", created.reporterId());
        assertEquals(ReportStatus.SUBMITTED, created.status());
        assertEquals(null, created.primaryReportId());
        verify(events).publishReportCreated(created);
    }

    @Test
    void groupsNearbySameCategoryReportsAndCountsDistinctResidentsForPriority() {
        Report primary = report("primary-1", "citizen-1", ReportStatus.SUBMITTED, null,
                ReportCategory.POTHOLE, 17.3850, 78.4867);
        Report existingLinked = report("linked-2", "citizen-2", ReportStatus.SUBMITTED, "primary-1",
                ReportCategory.POTHOLE, 17.3850, 78.4869);
        List<Report> linkedReports = new ArrayList<>(List.of(existingLinked));
        AtomicReference<Report> newlyLinked = new AtomicReference<>();

        when(reports.findByPrimaryReportIdIsNullAndCategoryAndStatusNotIn(
                eq(ReportCategory.POTHOLE), anyCollection())).thenReturn(List.of(primary));
        when(reports.save(any(Report.class))).thenAnswer(call -> {
            Report saved = withId(call.getArgument(0), "linked-3");
            newlyLinked.set(saved);
            linkedReports.add(saved);
            return saved;
        });
        when(reports.findById("primary-1")).thenReturn(Optional.of(primary));
        when(reports.findByPrimaryReportIdOrderByCreatedAtAsc("primary-1"))
                .thenAnswer(call -> new ArrayList<>(linkedReports));

        Report linked = reportService.create(request("citizen-3", 17.3850, 78.4870,
                ReportCategory.POTHOLE), "citizen-3");

        assertEquals("primary-1", linked.primaryReportId());
        assertEquals(3, linked.supportCount());
        verify(events).publishReportCreated(newlyLinked.get());

        when(reports.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(primary, existingLinked, newlyLinked.get()));
        List<Report> adminQueue = reportService.findAllForUser("admin-1", true);

        assertEquals(3, adminQueue.get(0).supportCount());
    }

    @Test
    void citizenCanConfirmFixedReportForTheirLinkedSubmission() {
        Report primary = report("primary-1", "citizen-1", ReportStatus.AWAITING_CITIZEN_CONFIRMATION,
                null, ReportCategory.STREETLIGHT, 17.3850, 78.4867);
        Report linked = report("linked-2", "citizen-2", ReportStatus.AWAITING_CITIZEN_CONFIRMATION,
                "primary-1", ReportCategory.STREETLIGHT, 17.3850, 78.4868);
        when(reports.findById("linked-2")).thenReturn(Optional.of(linked));
        when(reports.findById("primary-1")).thenReturn(Optional.of(primary));
        when(reports.findByPrimaryReportIdOrderByCreatedAtAsc("primary-1")).thenReturn(List.of(linked));
        when(reports.save(any(Report.class))).thenAnswer(call -> call.getArgument(0));

        Report resolved = reportService.applyCitizenResolution(
                "linked-2", "citizen-2", CitizenResolutionAction.CONFIRM_FIXED);

        assertEquals(ReportStatus.RESOLVED, resolved.status());
        verify(reports).save(argThat(saved -> "primary-1".equals(saved.id())
                && saved.status() == ReportStatus.RESOLVED));
        verify(reports).save(argThat(saved -> "linked-2".equals(saved.id())
                && saved.status() == ReportStatus.RESOLVED));
        verify(events).publishReportStatusChanged(argThat(saved -> "primary-1".equals(saved.id())
                && saved.status() == ReportStatus.RESOLVED));
        verify(events).publishReportStatusChanged(argThat(saved -> "linked-2".equals(saved.id())
                && saved.status() == ReportStatus.RESOLVED));
    }

    @Test
    void citizenCanReopenResolvedIssue() {
        Report primary = report("primary-1", "citizen-1", ReportStatus.RESOLVED,
                null, ReportCategory.STREETLIGHT, 17.3850, 78.4867);
        when(reports.findById("primary-1")).thenReturn(Optional.of(primary));
        when(reports.findByPrimaryReportIdOrderByCreatedAtAsc("primary-1")).thenReturn(List.of());
        when(reports.save(any(Report.class))).thenAnswer(call -> call.getArgument(0));

        Report reopened = reportService.applyCitizenResolution(
                "primary-1", "citizen-1", CitizenResolutionAction.REOPEN);

        assertEquals(ReportStatus.REOPENED, reopened.status());
        verify(reports).save(argThat(saved -> "primary-1".equals(saved.id())
                && saved.status() == ReportStatus.REOPENED));
        verify(events).publishReportStatusChanged(argThat(saved -> "primary-1".equals(saved.id())
                && saved.status() == ReportStatus.REOPENED));
    }

    private static CreateReportRequest request(String reporter, double latitude, double longitude,
            ReportCategory category) {
        return new CreateReportRequest(reporter, "Road problem", category,
                "A civic issue needs attention", latitude, longitude, null);
    }

    private static Report report(String id, String reporter, ReportStatus status, String primaryId,
            ReportCategory category, double latitude, double longitude) {
        return new Report(id, reporter, "Road problem", category, "A civic issue needs attention",
                latitude, longitude, null, status, CREATED_AT, CREATED_AT, primaryId, 1);
    }

    private static Report withId(Report report, String id) {
        return new Report(id, report.reporterId(), report.title(), report.category(), report.description(),
                report.latitude(), report.longitude(), report.photoUrl(), report.status(), report.createdAt(),
                report.updatedAt(), report.primaryReportId(), report.supportCount());
    }
}
