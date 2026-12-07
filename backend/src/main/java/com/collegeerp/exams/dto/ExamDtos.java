package com.collegeerp.exams.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class ExamDtos {
    private ExamDtos() {}

    public record CreateExamSessionRequest(
            @NotNull UUID semesterId,
            @NotNull UUID courseId,
            @NotBlank String examType,
            @NotBlank String title,
            @NotNull @DecimalMin("1.0") BigDecimal maxMarks,
            @NotNull @DecimalMin("0.0") BigDecimal passMarks
    ) {}

    public record BulkImportReport(
            int totalRows,
            int importedCount,
            List<String> errors
    ) {}

    public record MarkEntryItem(
            @NotNull UUID studentId,
            @NotNull @DecimalMin("0.0") BigDecimal marksObtained,
            boolean absent,
            String remarks
    ) {}

    public record BatchMarkRequest(
            @NotEmpty List<MarkEntryItem> entries
    ) {}

    public record StudentExamSummaryResponse(
            UUID studentId,
            BigDecimal latestSgpa,
            BigDecimal cgpa,
            int activeArrears,
            List<CourseResultItem> results
    ) {}

    public record CourseResultItem(
            UUID examSessionId,
            String examType,
            String title,
            UUID courseId,
            BigDecimal marksObtained,
            BigDecimal maxMarks,
            String gradeLetter,
            BigDecimal gradePoint,
            boolean absent,
            boolean arrear
    ) {}
}