package com.civicrise.report.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;
import com.civicrise.report.model.Report;
import com.civicrise.report.model.ReportCategory;
import com.civicrise.report.model.ReportStatus;

public interface ReportRepository extends MongoRepository<Report, String> {
    List<Report> findAllByOrderByCreatedAtDesc();
    List<Report> findByReporterIdOrderByCreatedAtDesc(String reporterId);
    List<Report> findByPrimaryReportIdIsNullAndCategoryAndStatusNotIn(
            ReportCategory category, Collection<ReportStatus> excludedStatuses);
    List<Report> findByPrimaryReportIdOrderByCreatedAtAsc(String primaryReportId);
}
