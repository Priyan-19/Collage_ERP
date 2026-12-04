package com.collegeerp.academics.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class RoleWorkspaceDtos {

    private RoleWorkspaceDtos() {
    }

    public record DepartmentInfo(
            UUID id,
            String code,
            String name,
            String programCode,
            String programName) {
    }

    public record DeptFacultyItem(
            UUID id,
            String fullName,
            String email,
            String phone,
            String role,
            boolean active) {
    }

    public record DeptCourseItem(
            UUID id,
            String courseCode,
            String courseName,
            int semesterNumber,
            BigDecimal credits,
            String courseType) {
    }

    public record DeptStudentItem(
            UUID id,
            String regNo,
            String rollNo,
            String fullName,
            String batchName,
            int semesterNumber,
            String section,
            String accessStatus) {
    }

    public record WorkspaceTimetableItem(
            UUID id,
            String dayOfWeek,
            int periodNumber,
            String courseCode,
            String courseName,
            String facultyName,
            String batchName,
            int semesterNumber,
            String section,
            String roomCode) {
    }

    public record HodWorkspaceResponse(
            DepartmentInfo department,
            List<DeptFacultyItem> faculty,
            List<DeptCourseItem> courses,
            List<DeptStudentItem> students,
            List<WorkspaceTimetableItem> timetable) {
    }

    public record FacultyCourseClassItem(
            UUID courseId,
            String courseCode,
            String courseName,
            String courseType,
            BigDecimal credits,
            UUID batchId,
            String batchName,
            UUID semesterId,
            int semesterNumber,
            String section) {
    }

    public record FacultyStudentItem(
            UUID id,
            String regNo,
            String rollNo,
            String fullName,
            String courseCode,
            String batchName,
            int semesterNumber,
            String section,
            String accessStatus) {
    }

    public record FacultyWorkspaceResponse(
            DepartmentInfo department,
            List<FacultyCourseClassItem> courses,
            List<FacultyStudentItem> students,
            List<WorkspaceTimetableItem> timetable) {
    }
}
