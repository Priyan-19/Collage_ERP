package com.collegeerp.campusdesk.controller;

import com.collegeerp.campusdesk.dto.CampusDeskDtos.*;
import com.collegeerp.campusdesk.service.CampusDeskService;
import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.security.UserPrincipal;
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
@RequestMapping("/api/v1/campus")
public class CampusDeskController {

    private final CampusDeskService campusDeskService;

    public CampusDeskController(CampusDeskService campusDeskService) {
        this.campusDeskService = campusDeskService;
    }

    @GetMapping("/library/loans")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'COE', 'HOD', 'FACULTY', 'ACCOUNTS', 'PARENT')")
    public ApiResponse<List<LibraryLoanResponse>> listLoans(
            @RequestParam(required = false) UUID studentId,
            HttpServletRequest request) {
        return ApiResponse.ok(campusDeskService.listLoans(studentId), request.getRequestURI());
    }

    @PostMapping("/library/loans")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'HOD', 'FACULTY')")
    public ResponseEntity<ApiResponse<LibraryLoanResponse>> issueBook(
            @Valid @RequestBody IssueBookRequest body,
            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(campusDeskService.issueBook(body), request.getRequestURI()));
    }

    @PostMapping("/library/loans/{loanId}/return")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'HOD', 'FACULTY')")
    public ApiResponse<LibraryLoanResponse> returnBook(
            @PathVariable UUID loanId,
            @RequestBody(required = false) ReturnBookRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(campusDeskService.returnBook(loanId, body), request.getRequestURI());
    }

    @GetMapping("/grievances")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'COE', 'HOD', 'FACULTY', 'ACCOUNTS', 'PARENT')")
    public ApiResponse<List<GrievanceResponse>> listGrievances(
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(campusDeskService.listGrievances(principal), request.getRequestURI());
    }

    @PostMapping("/grievances")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'COE', 'HOD', 'FACULTY', 'ACCOUNTS', 'PARENT')")
    public ResponseEntity<ApiResponse<GrievanceResponse>> createGrievance(
            @Valid @RequestBody CreateGrievanceRequest body,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(campusDeskService.createGrievance(body, principal), request.getRequestURI()));
    }

    @PatchMapping("/grievances/{ticketId}/resolve")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'HOD', 'ACCOUNTS', 'COE')")
    public ApiResponse<GrievanceResponse> resolveGrievance(
            @PathVariable UUID ticketId,
            @Valid @RequestBody ResolveGrievanceRequest body,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(campusDeskService.resolveGrievance(ticketId, body, principal.userId()), request.getRequestURI());
    }

    @GetMapping("/directory")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'COE', 'HOD', 'FACULTY', 'ACCOUNTS', 'PARENT')")
    public ApiResponse<List<DirectoryContactResponse>> getDirectory(HttpServletRequest request) {
        return ApiResponse.ok(campusDeskService.getMentorAndHodDirectory(), request.getRequestURI());
    }
}
