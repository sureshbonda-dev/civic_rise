package com.civicrise.report.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.civicrise.report.dto.CreateReportRequest;
import com.civicrise.report.dto.CitizenResolutionAction;
import com.civicrise.report.messaging.ReportEventPublisher;
import com.civicrise.report.model.Report;
import com.civicrise.report.model.ReportStatus;
import com.civicrise.report.repository.ReportRepository;

@Service
public class ReportService {
    private static final Map<ReportStatus, Set<ReportStatus>> ALLOWED_TRANSITIONS = Map.of(
        ReportStatus.SUBMITTED, Set.of(ReportStatus.UNDER_REVIEW, ReportStatus.REJECTED),
        ReportStatus.UNDER_REVIEW, Set.of(ReportStatus.ASSIGNED, ReportStatus.REJECTED),
        ReportStatus.ASSIGNED, Set.of(ReportStatus.IN_PROGRESS, ReportStatus.REJECTED),
        ReportStatus.IN_PROGRESS, Set.of(ReportStatus.AWAITING_CITIZEN_CONFIRMATION),
        ReportStatus.AWAITING_CITIZEN_CONFIRMATION, Set.of(ReportStatus.RESOLVED, ReportStatus.REOPENED),
        ReportStatus.REOPENED, Set.of(ReportStatus.ASSIGNED, ReportStatus.IN_PROGRESS)
    );

    private final ReportRepository reportRepository;
    private final ReportEventPublisher eventPublisher;
    private final DuplicateReportMatcher duplicateMatcher;

    public ReportService(
            ReportRepository reportRepository,
            ReportEventPublisher eventPublisher,
            DuplicateReportMatcher duplicateMatcher) {
        this.reportRepository = reportRepository;
        this.eventPublisher = eventPublisher;
        this.duplicateMatcher = duplicateMatcher;
    }

    public Report create(CreateReportRequest request, String authenticatedReporterId) {
        Instant now = Instant.now();
        var matchingPrimary = duplicateMatcher.findNearestPrimary(request);

        if (matchingPrimary.isEmpty()) {
            Report primary = new Report(
                    null, authenticatedReporterId, request.title().trim(), request.category(),
                    request.description().trim(), request.latitude(), request.longitude(),
                    request.photoUrl(), ReportStatus.SUBMITTED, now, now, null, 1);
            Report savedPrimary = reportRepository.save(primary);
            eventPublisher.publishReportCreated(savedPrimary);
            return savedPrimary;
        }

        Report primary = matchingPrimary.get();
        if (primary.status() == ReportStatus.AWAITING_CITIZEN_CONFIRMATION) {
            primary = updateGroupStatus(primary, ReportStatus.REOPENED);
        }

        Report relatedReport = new Report(
                null, authenticatedReporterId, request.title().trim(), request.category(),
                request.description().trim(), request.latitude(), request.longitude(),
                request.photoUrl(), primary.status(), now, now, primary.id(), 1);
        Report savedRelatedReport = reportRepository.save(relatedReport)
                .withSupportCount(countDistinctReporters(primary.id()));
        eventPublisher.publishReportCreated(savedRelatedReport);
        return savedRelatedReport;
    }

    public List<Report> findAllForUser(String userId, boolean admin) {
        List<Report> visibleReports = admin
                ? reportRepository.findAllByOrderByCreatedAtDesc()
                : reportRepository.findByReporterIdOrderByCreatedAtDesc(userId);
        return enrichSupportCounts(visibleReports, admin ? visibleReports : null);
    }

    public Report findByIdForUser(String id, String userId, boolean admin) {
        Report report = findExistingReport(id);
        if (!admin && !report.reporterId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found: " + id);
        }
        return enrichSupportCounts(List.of(report), null).get(0);
    }

    public Report updateStatus(String id, ReportStatus newStatus) {
        Report requested = findExistingReport(id);
        String primaryId = requested.primaryReportId() == null
                ? requested.id()
                : requested.primaryReportId();
        Report primary = findExistingReport(primaryId);

        Set<ReportStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(primary.status(), Set.of());
        if (!allowed.contains(newStatus)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Cannot change status from " + primary.status() + " to " + newStatus);
        }
        return updateGroupStatus(primary, newStatus);
    }

    public Report applyCitizenResolution(String id, String reporterId, CitizenResolutionAction action) {
        Report requested = findExistingReport(id);
        String primaryId = requested.primaryReportId() == null ? requested.id() : requested.primaryReportId();
        Report primary = findExistingReport(primaryId);

        boolean belongsToGroup = primary.reporterId().equals(reporterId)
                || reportRepository.findByPrimaryReportIdOrderByCreatedAtAsc(primary.id()).stream()
                        .anyMatch(member -> member.reporterId().equals(reporterId));
        if (!belongsToGroup) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found.");
        }

        ReportStatus nextStatus;
        if (action == CitizenResolutionAction.CONFIRM_FIXED) {
            if (primary.status() != ReportStatus.AWAITING_CITIZEN_CONFIRMATION) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This report is not waiting for citizen confirmation.");
            }
            nextStatus = ReportStatus.RESOLVED;
        } else if (action == CitizenResolutionAction.REOPEN) {
            if (primary.status() != ReportStatus.AWAITING_CITIZEN_CONFIRMATION
                    && primary.status() != ReportStatus.RESOLVED) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This report cannot be reopened from its current status.");
            }
            nextStatus = ReportStatus.REOPENED;
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid resolution action.");
        }

        return updateGroupStatus(primary, nextStatus);
    }

    private Report updateGroupStatus(Report primary, ReportStatus newStatus) {
        List<Report> group = new ArrayList<>();
        group.add(primary);
        group.addAll(reportRepository.findByPrimaryReportIdOrderByCreatedAtAsc(primary.id()));

        Report updatedPrimary = null;
        for (Report member : group) {
            Report updated = reportRepository.save(member.withStatus(newStatus));
            eventPublisher.publishReportStatusChanged(updated);
            if (member.id().equals(primary.id())) {
                updatedPrimary = updated;
            }
        }
        return updatedPrimary.withSupportCount(countDistinctReporters(primary.id()));
    }

    private List<Report> enrichSupportCounts(List<Report> visibleReports, List<Report> allReports) {
        if (visibleReports.isEmpty()) {
            return visibleReports;
        }

        Map<String, Set<String>> reportersByPrimary = new HashMap<>();
        for (Report report : visibleReports) {
            addReporter(reportersByPrimary, primaryId(report), report.reporterId());
        }

        if (allReports != null) {
            for (Report report : allReports) {
                addReporter(reportersByPrimary, primaryId(report), report.reporterId());
            }
        } else {
            Set<String> primaryIds = new HashSet<>();
            visibleReports.forEach(report -> primaryIds.add(primaryId(report)));
            for (String primaryId : primaryIds) {
                reportRepository.findById(primaryId)
                        .ifPresent(primary -> addReporter(reportersByPrimary, primaryId, primary.reporterId()));
                reportRepository.findByPrimaryReportIdOrderByCreatedAtAsc(primaryId)
                        .forEach(report -> addReporter(reportersByPrimary, primaryId, report.reporterId()));
            }
        }

        return visibleReports.stream()
                .map(report -> report.withSupportCount(
                        reportersByPrimary.getOrDefault(primaryId(report), Set.of()).size()))
                .toList();
    }

    private int countDistinctReporters(String primaryId) {
        Set<String> reporterIds = new HashSet<>();
        reportRepository.findById(primaryId)
                .ifPresent(primary -> addReporterToSet(reporterIds, primary.reporterId()));
        reportRepository.findByPrimaryReportIdOrderByCreatedAtAsc(primaryId)
                .forEach(report -> addReporterToSet(reporterIds, report.reporterId()));
        return Math.max(1, reporterIds.size());
    }

    private String primaryId(Report report) {
        return report.primaryReportId() == null ? report.id() : report.primaryReportId();
    }

    private void addReporter(Map<String, Set<String>> reportersByPrimary, String primaryId, String reporterId) {
        if (reporterId != null && !reporterId.isBlank()) {
            reportersByPrimary.computeIfAbsent(primaryId, ignored -> new HashSet<>()).add(reporterId);
        }
    }

    private void addReporterToSet(Set<String> reporterIds, String reporterId) {
        if (reporterId != null && !reporterId.isBlank()) {
            reporterIds.add(reporterId);
        }
    }

    private Report findExistingReport(String id) {
        return reportRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found: " + id));
    }
}
