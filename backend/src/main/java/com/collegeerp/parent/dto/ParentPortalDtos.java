package com.collegeerp.parent.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class ParentPortalDtos {

    private ParentPortalDtos() {
    }

    public record WardProfileSummary(
            UUID studentId,
            String regNo,
            String rollNo,
            String fullName,
            String departmentCode,
            String departmentName,
            String batchName,
            int semesterNumber,
            String section,
            String accessStatus,
            String bloodGroup,
            String schoolingDetails,
            String previousSemDetails,
            String extracurricularActivities,
            LocalDate dateOfBirth,
            String gender,
            String studentPhone,
            String studentEmail,
            String address,
            String emergencyContact) {
    }

    public record TodayPeriodStatus(
            int periodNumber,
            String courseCode,
            String courseName,
            String status,
            String topicCovered) {
    }

    public record WardDashboardResponse(
            WardProfileSummary profile,
            int attendedPeriods,
            int totalPeriods,
            BigDecimal overallPercentage,
            boolean below75Alert,
            BigDecimal pendingFeeTotal,
            int upcomingEventsCount,
            List<TodayPeriodStatus> todayPeriods) {
    }

    public record SubjectAttendanceItem(
            UUID courseId,
            String courseCode,
            String courseName,
            int attendedPeriods,
            int totalPeriods,
            BigDecimal percentage,
            String thresholdStatus,
            int classesNeededFor75) {
    }

    public record RecentAttendanceRecord(
            LocalDate sessionDate,
            int periodNumber,
            String courseCode,
            String courseName,
            String status,
            String remarks) {
    }

    public record WardAttendanceResponse(
            int attendedPeriods,
            int totalPeriods,
            BigDecimal overallPercentage,
            List<SubjectAttendanceItem> subjects,
            List<RecentAttendanceRecord> recentRecords) {
    }

    public record WardTimetableSlot(
            String dayOfWeek,
            int periodNumber,
            String courseCode,
            String courseName,
            String facultyName,
            String roomCode) {
    }

    public record WardCalendarEvent(
            UUID id,
            String title,
            String eventType,
            LocalDate startDate,
            LocalDate endDate,
            String description) {
    }

    public record WardAssignmentItem(
            UUID id,
            String courseCode,
            String courseName,
            String title,
            String description,
            LocalDate dueDate,
            BigDecimal maxMarks,
            String facultyName) {
    }

    public record WardInvoiceItem(
            UUID id,
            String invoiceNumber,
            BigDecimal grossAmount,
            BigDecimal scholarshipDiscount,
            BigDecimal netAmount,
            LocalDate dueDate,
            String status,
            Instant paidAt) {
    }

    public record ParentCircularItem(
            UUID id,
            String title,
            String content,
            String category,
            String targetAudience,
            boolean pinned,
            Instant publishedAt) {
    }

    public record WardPlacementApplicationItem(
            UUID id,
            String companyName,
            String jobRole,
            BigDecimal packageLpa,
            LocalDate driveDate,
            String status,
            int roundsCleared,
            String eliminatedRound,
            boolean offerLetterReceived,
            String offerPackage,
            String remarks) {
    }

    public record WardPlacementSummaryResponse(
            int companiesAttended,
            int totalRoundsCleared,
            int offerLettersCount,
            int eliminatedCount,
            List<WardPlacementApplicationItem> applications) {
    }
}
