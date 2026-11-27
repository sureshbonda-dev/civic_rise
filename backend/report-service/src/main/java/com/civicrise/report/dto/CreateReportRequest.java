package com.civicrise.report.dto;

import com.civicrise.report.model.ReportCategory;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateReportRequest(
        @NotBlank
        @Size(max = 100)
        String reporterId,

        @NotBlank
        @Size(max = 120)
        String title,

        @NotNull
        ReportCategory category,

        @NotBlank
        @Size(max = 2000)
        String description,

        @NotNull
        @DecimalMin("-90.0")
        @DecimalMax("90.0")
        Double latitude,

        @NotNull
        @DecimalMin("-180.0")
        @DecimalMax("180.0")
        Double longitude,

        @Size(max = 500)
        String photoUrl
) {
}
