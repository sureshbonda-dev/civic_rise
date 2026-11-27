package com.civicrise.report.dto;

import jakarta.validation.constraints.NotNull;

public record CitizenResolutionRequest(@NotNull CitizenResolutionAction action) {
}
