package com.civicrise.report.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.civicrise.report.dto.CreateReportRequest;
import com.civicrise.report.model.Report;
import com.civicrise.report.model.ReportCategory;
import com.civicrise.report.model.ReportStatus;
import com.civicrise.report.repository.ReportRepository;

@Component
public class DuplicateReportMatcher {
    private static final double EARTH_RADIUS_METERS = 6_371_000.0;
    private static final List<ReportStatus> CLOSED_STATUSES =
            List.of(ReportStatus.RESOLVED, ReportStatus.REJECTED);

    private final ReportRepository reportRepository;
    private final double radiusMeters;

    public DuplicateReportMatcher(
            ReportRepository reportRepository,
            @Value("${civicrise.duplicate.radius-meters:75}") double radiusMeters) {
        this.reportRepository = reportRepository;
        this.radiusMeters = Math.max(1.0, radiusMeters);
    }

    public Optional<Report> findNearestPrimary(CreateReportRequest request) {
        return reportRepository
                .findByPrimaryReportIdIsNullAndCategoryAndStatusNotIn(
                        request.category(), CLOSED_STATUSES)
                .stream()
                .filter(candidate -> distanceMeters(
                        request.latitude(), request.longitude(),
                        candidate.latitude(), candidate.longitude()) <= radiusMeters)
                .min((left, right) -> Double.compare(
                        distanceMeters(request.latitude(), request.longitude(), left.latitude(), left.longitude()),
                        distanceMeters(request.latitude(), request.longitude(), right.latitude(), right.longitude())));
    }

    private double distanceMeters(double latitudeA, double longitudeA, double latitudeB, double longitudeB) {
        double latA = Math.toRadians(latitudeA);
        double latB = Math.toRadians(latitudeB);
        double deltaLat = Math.toRadians(latitudeB - latitudeA);
        double deltaLon = Math.toRadians(longitudeB - longitudeA);

        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
                + Math.cos(latA) * Math.cos(latB)
                * Math.sin(deltaLon / 2) * Math.sin(deltaLon / 2);
        return EARTH_RADIUS_METERS * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
