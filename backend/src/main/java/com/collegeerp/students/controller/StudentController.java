package com.collegeerp.students.controller;

import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.students.dto.StudentDtos.BulkImportReport;
import com.collegeerp.students.dto.StudentDtos.CreateStudentRequest;
import com.collegeerp.students.dto.StudentDtos.StudentResponse;
import com.collegeerp.students.dto.StudentDtos.UpdateStudentRequest;
import com.collegeerp.students.service.StudentBulkImportService;
import com.collegeerp.students.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/students")
@Tag(name = "Campus Admin - Students", description = "Student Registry and Bulk Excel/CSV Import")
@SecurityRequirement(name = "bearerAuth")
public class StudentController {

    private final StudentService studentService;
    private final StudentBulkImportService bulkImportService;

    public StudentController(
            StudentService studentService,
            StudentBulkImportService bulkImportService) {
        this.studentService = studentService;
        this.bulkImportService = bulkImportService;
    }

    @GetMapping
    @Operation(summary = "List and filter students in the current college")
    public ApiResponse<List<StudentResponse>> listStudents(
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) UUID batchId,
            @RequestParam(required = false) UUID semesterId,
            @RequestParam(required = false) String accessStatus,
            @RequestParam(required = false) String search,
            HttpServletRequest request) {
        return ApiResponse.ok(
                studentService.listStudents(departmentId, batchId, semesterId, accessStatus, search),
                request.getRequestURI());
    }

    @PostMapping
    @Operation(summary = "Register a single student and link parent")
    public ResponseEntity<ApiResponse<StudentResponse>> createStudent(
            @Valid @RequestBody CreateStudentRequest body,
            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(studentService.createStudent(body), request.getRequestURI()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update student details or access status")
    public ApiResponse<StudentResponse> updateStudent(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStudentRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(studentService.updateStudent(id, body), request.getRequestURI());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a student record")
    public ApiResponse<Void> deleteStudent(
            @PathVariable UUID id,
            HttpServletRequest request) {
        studentService.deleteStudent(id);
        return ApiResponse.ok(null, request.getRequestURI());
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Bulk import students and parent contacts from CSV or Excel (.xlsx/.xls)")
    public ApiResponse<BulkImportReport> importStudents(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request) {
        return ApiResponse.ok(bulkImportService.importStudents(file), request.getRequestURI());
    }
}