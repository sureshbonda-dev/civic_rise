package com.civicrise.report.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import com.civicrise.report.dto.CreateReportRequest;
import com.civicrise.report.model.Report;
import com.civicrise.report.model.ReportCategory;
import com.civicrise.report.model.ReportStatus;
import com.civicrise.report.repository.ReportRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DuplicateReportMatcherTest {
    @Mock private ReportRepository reports;

    @Test
    void linksSameCategoryReportWithinSeventyFiveMetersToNearestPrimary() {
        Report farther = report("farther", ReportCategory.STREETLIGHT, 17.3850, 78.4872);
        Report nearest = report("nearest", ReportCategory.STREETLIGHT, 17.3850, 78.4868);
        when(reports.findByPrimaryReportIdIsNullAndCategoryAndStatusNotIn(
                eq(ReportCategory.STREETLIGHT), anyCollection())).thenReturn(List.of(farther, nearest));
        DuplicateReportMatcher matcher = new DuplicateReportMatcher(reports, 75);

        var result = matcher.findNearestPrimary(request(17.3850, 78.4867, ReportCategory.STREETLIGHT));

        assertEquals("nearest", result.orElseThrow().id());
        verify(reports).findByPrimaryReportIdIsNullAndCategoryAndStatusNotIn(
                eq(ReportCategory.STREETLIGHT), anyCollection());
    }

    @Test
    void doesNotLinkReportOutsideSeventyFiveMeters() {
        Report farReport = report("far", ReportCategory.POTHOLE, 17.3850, 78.4885);
        when(reports.findByPrimaryReportIdIsNullAndCategoryAndStatusNotIn(
                eq(ReportCategory.POTHOLE), anyCollection())).thenReturn(List.of(farReport));
        DuplicateReportMatcher matcher = new DuplicateReportMatcher(reports, 75);

        var result = matcher.findNearestPrimary(request(17.3850, 78.4867, ReportCategory.POTHOLE));

        assertTrue(result.isEmpty());
    }

    @Test
    void asksForMatchingCategorySoNearbyDifferentProblemsStaySeparate() {
        when(reports.findByPrimaryReportIdIsNullAndCategoryAndStatusNotIn(
                eq(ReportCategory.POTHOLE), anyCollection())).thenReturn(List.of());
        DuplicateReportMatcher matcher = new DuplicateReportMatcher(reports, 75);

        var result = matcher.findNearestPrimary(request(17.3850, 78.4868, ReportCategory.POTHOLE));

        assertTrue(result.isEmpty());
        verify(reports).findByPrimaryReportIdIsNullAndCategoryAndStatusNotIn(
                eq(ReportCategory.POTHOLE), anyCollection());
    }

    private static Report report(String id, ReportCategory category, double latitude, double longitude) {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        return new Report(id, "resident-1", "Civic issue", category,
                "The light is out", latitude, longitude, null, ReportStatus.SUBMITTED,
                now, now, null, 1);
    }

    private static CreateReportRequest request(double latitude, double longitude, ReportCategory category) {
        return new CreateReportRequest("resident-new", "Streetlight out", category,
                "The light is out", latitude, longitude, null);
    }
}
