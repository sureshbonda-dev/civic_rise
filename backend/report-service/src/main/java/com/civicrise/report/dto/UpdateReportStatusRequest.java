package com.civicrise.report.dto;

import com.civicrise.report.model.ReportStatus;

import jakarta.validation.constraints.NotNull;

public record UpdateReportStatusRequest(
        @NotNull ReportStatus status
) {
}
