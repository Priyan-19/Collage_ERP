package com.collegeerp.fees.controller;

import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.fees.dto.FeeDtos.*;
import com.collegeerp.fees.service.FeeEngineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
    @Operation(summary = "List configured semester fee structures")
    public ApiResponse<List<FeeStructureResponse>> listStructures(
            @RequestParam(required = false) UUID batchId,
            @RequestParam(required = false) UUID semesterId,
            HttpServletRequest request) {
        return ApiResponse.ok(feeEngineService.listStructures(batchId, semesterId), request.getRequestURI());
    }

    @PostMapping("/structures")
    @Operation(summary = "Add a fee head item to a semester fee structure")
    public ResponseEntity<ApiResponse<FeeStructureResponse>> createStructure(
            @Valid @RequestBody CreateFeeStructureRequest body,
            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(feeEngineService.createStructure(body), request.getRequestURI()));
    }

    @DeleteMapping("/structures/{id}")
    @Operation(summary = "Delete a fee structure item")
    public ApiResponse<Void> deleteStructure(@PathVariable UUID id, HttpServletRequest request) {
        feeEngineService.deleteStructure(id);
        return ApiResponse.ok(null, request.getRequestURI());
    }

    @GetMapping("/scholarships")
    @Operation(summary = "List student scholarships and concessions")
    public ApiResponse<List<ScholarshipResponse>> listScholarships(
            @RequestParam(required = false) UUID semesterId,
            HttpServletRequest request) {
        return ApiResponse.ok(feeEngineService.listScholarships(semesterId), request.getRequestURI());
    }

    @PostMapping("/scholarships")
    @Operation(summary = "Assign a scholarship or fee concession to a student")
    public ResponseEntity<ApiResponse<ScholarshipResponse>> createScholarship(
            @Valid @RequestBody CreateScholarshipRequest body,
            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(feeEngineService.createScholarship(body), request.getRequestURI()));
    }

    @DeleteMapping("/scholarships/{id}")
    @Operation(summary = "Delete a scholarship assignment")
    public ApiResponse<Void> deleteScholarship(@PathVariable UUID id, HttpServletRequest request) {
        feeEngineService.deleteScholarship(id);
        return ApiResponse.ok(null, request.getRequestURI());
    }

    @GetMapping("/invoices")
    @Operation(summary = "List generated student fee invoices")
    public ApiResponse<List<StudentInvoiceResponse>> listInvoices(
            @RequestParam(required = false) UUID semesterId,
            @RequestParam(required = false) String status,
            HttpServletRequest request) {
        return ApiResponse.ok(feeEngineService.listInvoices(semesterId, status), request.getRequestURI());
    }

    @PostMapping("/invoices/generate")
    @Operation(summary = "Generate or recalculate semester fee invoices in batch for a program, batch & semester")
    public ApiResponse<BatchInvoiceGenerationResponse> generateBatchInvoices(
            @Valid @RequestBody GenerateInvoicesRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(feeEngineService.generateBatchInvoices(body), request.getRequestURI());
    }
}