package com.collegeerp.fees.controller;

import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.security.UserPrincipal;
import com.collegeerp.fees.dto.FeeDtos.*;
import com.collegeerp.fees.service.FeeEngineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/accounts/fees")
@Tag(name = "Accounts - Fees & Scholarships", description = "Fee Structures, Concessions & Batch Invoice Generation")
@SecurityRequirement(name = "bearerAuth")
public class AccountsFeeController {

    private final FeeEngineService feeEngineService;

    public AccountsFeeController(FeeEngineService feeEngineService) {
        this.feeEngineService = feeEngineService;
    }

    @GetMapping("/structures")
    @PreAuthorize("hasAnyRole('ACCOUNTS', 'COLLEGE_ADMIN')")
    @Operation(summary = "List configured semester fee structures")
    public ApiResponse<List<FeeStructureResponse>> listStructures(
            @RequestParam(required = false) UUID batchId,
            @RequestParam(required = false) UUID semesterId,
            HttpServletRequest request) {
        return ApiResponse.ok(feeEngineService.listStructures(batchId, semesterId), request.getRequestURI());
    }

    @PostMapping("/structures")
    @PreAuthorize("hasRole('ACCOUNTS')")
    @Operation(summary = "Add a fee head item to a semester fee structure (Accounts only)")
    public ResponseEntity<ApiResponse<FeeStructureResponse>> createStructure(
            @Valid @RequestBody CreateFeeStructureRequest body,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(feeEngineService.createStructure(body, principal), request.getRequestURI()));
    }

    @DeleteMapping("/structures/{id}")
    @PreAuthorize("hasRole('ACCOUNTS')")
    @Operation(summary = "Delete a fee structure item (Accounts only)")
    public ApiResponse<Void> deleteStructure(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        feeEngineService.deleteStructure(id, principal);
        return ApiResponse.ok(null, request.getRequestURI());
    }

    @GetMapping("/scholarships")
    @PreAuthorize("hasAnyRole('ACCOUNTS', 'COLLEGE_ADMIN')")
    @Operation(summary = "List student scholarships and concessions")
    public ApiResponse<List<ScholarshipResponse>> listScholarships(
            @RequestParam(required = false) UUID semesterId,
            HttpServletRequest request) {
        return ApiResponse.ok(feeEngineService.listScholarships(semesterId), request.getRequestURI());
    }

    @PostMapping("/scholarships")
    @PreAuthorize("hasRole('ACCOUNTS')")
    @Operation(summary = "Assign a scholarship or fee concession to a student (Accounts only)")
    public ResponseEntity<ApiResponse<ScholarshipResponse>> createScholarship(
            @Valid @RequestBody CreateScholarshipRequest body,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(feeEngineService.createScholarship(body, principal), request.getRequestURI()));
    }

    @DeleteMapping("/scholarships/{id}")
    @PreAuthorize("hasRole('ACCOUNTS')")
    @Operation(summary = "Delete a scholarship assignment (Accounts only)")
    public ApiResponse<Void> deleteScholarship(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        feeEngineService.deleteScholarship(id, principal);
        return ApiResponse.ok(null, request.getRequestURI());
    }

    @GetMapping("/invoices")
    @PreAuthorize("hasAnyRole('ACCOUNTS', 'COLLEGE_ADMIN')")
    @Operation(summary = "List generated student fee invoices")
    public ApiResponse<List<StudentInvoiceResponse>> listInvoices(
            @RequestParam(required = false) UUID semesterId,
            @RequestParam(required = false) String status,
            HttpServletRequest request) {
        return ApiResponse.ok(feeEngineService.listInvoices(semesterId, status), request.getRequestURI());
    }

    @PostMapping("/invoices/generate")
    @PreAuthorize("hasRole('ACCOUNTS')")
    @Operation(summary = "Generate or recalculate semester fee invoices in batch (Accounts only)")
    public ApiResponse<BatchInvoiceGenerationResponse> generateBatchInvoices(
            @Valid @RequestBody GenerateInvoicesRequest body,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(feeEngineService.generateBatchInvoices(body, principal), request.getRequestURI());
    }
}