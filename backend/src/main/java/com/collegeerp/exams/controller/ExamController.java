package com.collegeerp.exams.controller;

import com.collegeerp.auth.domain.UserRole;
import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.security.UserPrincipal;
import com.collegeerp.exams.domain.ExamSessionEntity;
import com.collegeerp.exams.dto.ExamDtos.*;
import com.collegeerp.exams.service.ExamEngineService;
import com.collegeerp.exams.service.GradeSheetPdfService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/exams")
public class ExamController {

    private final ExamEngineService examService;
    private final GradeSheetPdfService gradeSheetPdfService;

    public ExamController(ExamEngineService examService, GradeSheetPdfService gradeSheetPdfService) {
        this.examService = examService;
        this.gradeSheetPdfService = gradeSheetPdfService;
    }

    @PostMapping("/sessions")
    @PreAuthorize("hasAnyRole('COE', 'HOD', 'FACULTY')")
    public ApiResponse<ExamSessionEntity> createSession(
            @Valid @RequestBody CreateExamSessionRequest req,
            HttpServletRequest request) {
        return ApiResponse.created(examService.createSession(req), request.getRequestURI());
    }

    @GetMapping("/sessions")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'COE', 'HOD', 'FACULTY')")
    public ApiResponse<List<ExamSessionEntity>> listSessions(
            @RequestParam UUID semesterId,
            HttpServletRequest request) {
        return ApiResponse.ok(examService.listBySemester(semesterId), request.getRequestURI());
    }

    @PostMapping("/sessions/{sessionId}/marks")
    @PreAuthorize("hasAnyRole('COE', 'HOD', 'FACULTY')")
    public ApiResponse<Void> saveBatchMarks(
            @PathVariable UUID sessionId,
            @Valid @RequestBody BatchMarkRequest req,
            HttpServletRequest request) {
        examService.saveBatchMarks(sessionId, req);
        return ApiResponse.ok(null, request.getRequestURI());
    }

    @PostMapping(value = "/sessions/{sessionId}/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('COE', 'HOD', 'FACULTY')")
    public ApiResponse<BulkImportReport> importExcel(
            @PathVariable UUID sessionId,
            @RequestPart("file") MultipartFile file,
            HttpServletRequest request) {
        return ApiResponse.ok(examService.importExcelMarks(sessionId, file), request.getRequestURI());
    }

    @PostMapping("/sessions/{sessionId}/verify")
    @PreAuthorize("hasRole('COE')")
    public ApiResponse<ExamSessionEntity> verify(
            @PathVariable UUID sessionId,
            HttpServletRequest request) {
        return ApiResponse.ok(examService.verifySession(sessionId), request.getRequestURI());
    }

    @PostMapping("/sessions/{sessionId}/publish")
    @PreAuthorize("hasRole('COE')")
    public ApiResponse<ExamSessionEntity> publish(
            @PathVariable UUID sessionId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(examService.publishSession(sessionId, principal.userId()), request.getRequestURI());
    }

    @GetMapping("/students/{studentId}/summary")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'COE', 'HOD', 'FACULTY', 'PARENT')")
    public ApiResponse<StudentExamSummaryResponse> studentSummary(
            @PathVariable UUID studentId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        boolean publishedOnly = principal.role() == UserRole.PARENT;
        return ApiResponse.ok(examService.getStudentSummary(studentId, publishedOnly), request.getRequestURI());
    }

    @GetMapping(value = "/students/{studentId}/grade-sheet.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'COE', 'HOD', 'FACULTY', 'PARENT')")
    public ResponseEntity<byte[]> downloadGradeSheetPdf(
            @PathVariable UUID studentId,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean publishedOnly = principal.role() == UserRole.PARENT;
        byte[] pdf = gradeSheetPdfService.generateGradeSheetPdf(studentId, publishedOnly);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"grade-sheet-" + studentId + ".pdf\"")
                .body(pdf);
    }
}
