package com.civicrise.report.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.civicrise.report.dto.CreateReportRequest;
import com.civicrise.report.dto.CitizenResolutionRequest;
import com.civicrise.report.dto.UpdateReportStatusRequest;
import com.civicrise.report.model.Report;
import com.civicrise.report.service.ReportService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "Reports", description = "Create, review, and track citizen infrastructure reports.")
@SecurityRequirement(name = "bearerAuth")
public class ReportController {
    private final ReportService reportService;
    public ReportController(ReportService reportService) { this.reportService = reportService; }

    @Operation(summary = "Submit a report", description = "Creates a report and links it to the nearest open report of the same category within the configured 75 m radius when one exists.")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Report created."),
            @ApiResponse(responseCode = "400", description = "Request fields failed validation."),
            @ApiResponse(responseCode = "401", description = "Bearer token is missing, invalid, or expired.")})
    @PostMapping
    public ResponseEntity<Report> create(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateReportRequest request) {
        Report created = reportService.create(request, jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Operation(summary = "List visible reports", description = "Administrators receive the citywide queue; citizens receive their own submissions, including linked reports.")
    @GetMapping
    public List<Report> findAll(@AuthenticationPrincipal Jwt jwt) {
        boolean admin = "ADMIN".equals(jwt.getClaimAsString("role"));
        return reportService.findAllForUser(jwt.getSubject(), admin);
    }

    @Operation(summary = "Get a report", description = "Returns a report visible to the authenticated citizen or administrator.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Report returned."),
            @ApiResponse(responseCode = "404", description = "Report does not exist or is not visible to this citizen.")})
    @GetMapping("/{id}")
    public Report findById(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        boolean admin = "ADMIN".equals(jwt.getClaimAsString("role"));
        return reportService.findByIdForUser(id, jwt.getSubject(), admin);
    }

    @Operation(summary = "Update report status", description = "Administrator-only status update. Follow the lifecycle; use AWAITING_CITIZEN_CONFIRMATION before the citizen confirms resolution.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Report status updated."),
            @ApiResponse(responseCode = "403", description = "Administrator role required."),
            @ApiResponse(responseCode = "404", description = "Report does not exist."),
            @ApiResponse(responseCode = "409", description = "Requested transition is not allowed from the current status.")})
    @PatchMapping("/{id}/status")
    public Report updateStatus(@PathVariable String id, @Valid @RequestBody UpdateReportStatusRequest request) {
        return reportService.updateStatus(id, request.status());
    }

    @Operation(summary = "Confirm or reopen a resolution", description = "A reporter who belongs to the issue group can confirm a proposed fix or reopen a resolved issue.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Citizen resolution action applied."),
            @ApiResponse(responseCode = "404", description = "Report is not part of the citizen's issue group."),
            @ApiResponse(responseCode = "409", description = "Action is not valid for the current report status.")})
    @PatchMapping("/{id}/citizen-resolution")
    public Report citizenResolution(@PathVariable String id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CitizenResolutionRequest request) {
        return reportService.applyCitizenResolution(id, jwt.getSubject(), request.action());
    }
}
