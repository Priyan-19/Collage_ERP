package com.collegeerp.exams.service;

import com.collegeerp.academics.domain.CourseEntity;
import com.collegeerp.academics.repository.CourseRepository;
import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.tenant.TenantContext;
import com.collegeerp.exams.domain.*;
import com.collegeerp.exams.dto.ExamDtos.*;
import com.collegeerp.exams.repository.*;
import com.collegeerp.notifications.service.NotificationDispatchService;
import com.collegeerp.students.domain.StudentEntity;
import com.collegeerp.students.repository.StudentRepository;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class ExamEngineService {

    private final ExamSessionRepository sessionRepo;
    private final ExamMarkRepository markRepo;
    private final StudentCgpaSummaryRepository cgpaRepo;
    private final StudentRepository studentRepo;
    private final CourseRepository courseRepo;
    private final NotificationDispatchService notificationService;

    public ExamEngineService(ExamSessionRepository sessionRepo,
                             ExamMarkRepository markRepo,
                             StudentCgpaSummaryRepository cgpaRepo,
                             StudentRepository studentRepo,
                             CourseRepository courseRepo,
                             NotificationDispatchService notificationService) {
        this.sessionRepo = sessionRepo;
        this.markRepo = markRepo;
        this.cgpaRepo = cgpaRepo;
        this.studentRepo = studentRepo;
        this.courseRepo = courseRepo;
        this.notificationService = notificationService;
    }

    @Transactional
    public ExamSessionEntity createSession(CreateExamSessionRequest req) {
        UUID collegeId = TenantContext.requireCollegeId();
        if (req.passMarks().compareTo(req.maxMarks()) > 0) {
            throw new BusinessRuleException("INVALID_PASS_MARKS", "passMarks cannot exceed maxMarks");
        }
        ExamSessionEntity entity = new ExamSessionEntity(
                collegeId, req.semesterId(), req.courseId(),
                req.examType(), req.title(), req.maxMarks(), req.passMarks()
        );
        return sessionRepo.save(entity);
    }

    @Transactional(readOnly = true)
    public List<ExamSessionEntity> listBySemester(UUID semesterId) {
        UUID collegeId = TenantContext.requireCollegeId();
        return sessionRepo.findByCollegeIdAndSemesterIdOrderByCreatedAtDesc(collegeId, semesterId);
    }

    @Transactional
    public void saveBatchMarks(UUID sessionId, BatchMarkRequest req) {
        UUID collegeId = TenantContext.requireCollegeId();
        ExamSessionEntity session = requireEditableSession(collegeId, sessionId);

        for (MarkEntryItem item : req.entries()) {
            upsertMark(collegeId, session, item.studentId(), item.marksObtained(), item.absent(), item.remarks());
        }
    }

    @Transactional
    public BulkImportReport importExcelMarks(UUID sessionId, MultipartFile file) {
        UUID collegeId = TenantContext.requireCollegeId();
        ExamSessionEntity session = requireEditableSession(collegeId, sessionId);

        List<String> errors = new ArrayList<>();
        int totalRows = 0;
        int imported = 0;

        try (InputStream is = file.getInputStream(); Workbook workbook = WorkbookFactory.create(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                totalRows++;

                String regNo = formatter.formatCellValue(row.getCell(0)).trim();
                String marksStr = formatter.formatCellValue(row.getCell(1)).trim();
                String absentStr = formatter.formatCellValue(row.getCell(2)).trim();
                String remarks = formatter.formatCellValue(row.getCell(3)).trim();

                Optional<StudentEntity> studentOpt = studentRepo.findByCollegeIdAndRegNoIgnoreCase(collegeId, regNo);
                if (studentOpt.isEmpty()) {
                    errors.add("Row " + (i + 1) + ": Unknown RegNo " + regNo);
                    continue;
                }

                boolean absent = "true".equalsIgnoreCase(absentStr) || "yes".equalsIgnoreCase(absentStr) || "AB".equalsIgnoreCase(marksStr);
                BigDecimal marks = absent ? BigDecimal.ZERO : new BigDecimal(marksStr);

                upsertMark(collegeId, session, studentOpt.get().getId(), marks, absent, remarks);
                imported++;
            }
        } catch (Exception e) {
            throw new BusinessRuleException("EXCEL_PARSE_ERROR", "Failed to parse Excel file: " + e.getMessage());
        }

        return new BulkImportReport(totalRows, imported, errors);
    }

    @Transactional
    public ExamSessionEntity verifySession(UUID sessionId) {
        UUID collegeId = TenantContext.requireCollegeId();
        ExamSessionEntity session = sessionRepo.findById(sessionId)
                .filter(s -> s.getCollegeId().equals(collegeId))
                .orElseThrow(() -> new ResourceNotFoundException("Exam session not found"));
        if (!"DRAFT".equals(session.getStatus())) {
            throw new BusinessRuleException("INVALID_SESSION_STATE", "Only DRAFT sessions can be verified");
        }
        session.setStatus("VERIFIED");
        return sessionRepo.save(session);
    }

    @Transactional
    public ExamSessionEntity publishSession(UUID sessionId, UUID coeUserId) {
        UUID collegeId = TenantContext.requireCollegeId();
        ExamSessionEntity session = sessionRepo.findById(sessionId)
                .filter(s -> s.getCollegeId().equals(collegeId))
                .orElseThrow(() -> new ResourceNotFoundException("Exam session not found"));
        if ("PUBLISHED".equals(session.getStatus())) {
            throw new BusinessRuleException("ALREADY_PUBLISHED", "Exam session is already published");
        }
        session.publish(coeUserId);
        ExamSessionEntity saved = sessionRepo.save(session);

        if ("END_SEM".equals(saved.getExamType())) {
            recalculateSemesterCgpa(collegeId, saved.getSemesterId());
        }

        List<ExamMarkEntity> publishedMarks = markRepo.findByCollegeIdAndExamSessionId(collegeId, saved.getId());
        for (ExamMarkEntity m : publishedMarks) {
            notificationService.notifyStudentParentsAsync(
                    collegeId,
                    m.getStudentId(),
                    "RESULT_PUBLISHED",
                    "Exam Result Published: " + saved.getTitle(),
                    "Marks (" + m.getMarksObtained() + "/" + saved.getMaxMarks() + ", Grade: "
                            + m.getGradeLetter() + ") have been published by CoE.");
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public StudentExamSummaryResponse getStudentSummary(UUID studentId, boolean publishedOnly) {
        UUID collegeId = TenantContext.requireCollegeId();
        List<ExamMarkEntity> allMarks = markRepo.findByCollegeIdAndStudentId(collegeId, studentId);

        Map<UUID, ExamSessionEntity> sessionMap = new HashMap<>();
        for (ExamMarkEntity m : allMarks) {
            sessionRepo.findById(m.getExamSessionId()).ifPresent(s -> sessionMap.put(s.getId(), s));
        }

        List<CourseResultItem> items = allMarks.stream()
                .filter(m -> {
                    ExamSessionEntity s = sessionMap.get(m.getExamSessionId());
                    return s != null && (!publishedOnly || "PUBLISHED".equals(s.getStatus()));
                })
                .map(m -> {
                    ExamSessionEntity s = sessionMap.get(m.getExamSessionId());
                    return new CourseResultItem(
                            s.getId(), s.getExamType(), s.getTitle(), s.getCourseId(),
                            m.getMarksObtained(), s.getMaxMarks(),
                            m.getGradeLetter(), m.getGradePoint(), m.isAbsent(), m.isArrear()
                    );
                })
                .toList();

        List<StudentCgpaSummaryEntity> summaries =
                cgpaRepo.findByCollegeIdAndStudentIdOrderByCalculatedAtAsc(collegeId, studentId);
        StudentCgpaSummaryEntity latest = summaries.isEmpty() ? null : summaries.get(summaries.size() - 1);

        return new StudentExamSummaryResponse(
                studentId,
                latest != null ? latest.getSgpa() : BigDecimal.ZERO,
                latest != null ? latest.getCgpa() : BigDecimal.ZERO,
                latest != null ? latest.getActiveArrears() : 0,
                items
        );
    }

    private ExamSessionEntity requireEditableSession(UUID collegeId, UUID sessionId) {
        ExamSessionEntity session = sessionRepo.findById(sessionId)
                .filter(s -> s.getCollegeId().equals(collegeId))
                .orElseThrow(() -> new ResourceNotFoundException("Exam session not found"));
        if ("PUBLISHED".equals(session.getStatus())) {
            throw new BusinessRuleException("SESSION_LOCKED", "Cannot modify marks of a PUBLISHED exam session");
        }
        return session;
    }

    private void upsertMark(UUID collegeId, ExamSessionEntity session, UUID studentId,
                            BigDecimal marks, boolean absent, String remarks) {
        if (marks.compareTo(session.getMaxMarks()) > 0) {
            throw new BusinessRuleException("MARKS_EXCEED_MAX", "Marks cannot exceed maxMarks (" + session.getMaxMarks() + ")");
        }
        GradeResult grade = computeGrade(marks, session.getMaxMarks(), session.getPassMarks(), absent);

        ExamMarkEntity entity = markRepo
                .findByCollegeIdAndExamSessionIdAndStudentId(collegeId, session.getId(), studentId)
                .orElseGet(() -> new ExamMarkEntity(collegeId, session.getId(), studentId, marks, absent, remarks));

        entity.updateScore(marks, absent, grade.letter(), grade.point(), grade.arrear(), remarks);
        markRepo.save(entity);
    }

    private void recalculateSemesterCgpa(UUID collegeId, UUID semesterId) {
        List<ExamSessionEntity> publishedEndSem = sessionRepo
                .findByCollegeIdAndSemesterIdAndStatus(collegeId, semesterId, "PUBLISHED")
                .stream()
                .filter(s -> "END_SEM".equals(s.getExamType()))
                .toList();

        Map<UUID, BigDecimal> courseCredits = new HashMap<>();
        for (ExamSessionEntity s : publishedEndSem) {
            courseRepo.findById(s.getCourseId())
                    .map(CourseEntity::getCredits)
                    .ifPresent(c -> courseCredits.put(s.getCourseId(), c));
        }

        // Group marks by student
        Map<UUID, List<ExamMarkEntity>> marksByStudent = new HashMap<>();
        for (ExamSessionEntity s : publishedEndSem) {
            for (ExamMarkEntity m : markRepo.findByCollegeIdAndExamSessionId(collegeId, s.getId())) {
                marksByStudent.computeIfAbsent(m.getStudentId(), k -> new ArrayList<>()).add(m);
            }
        }

        Map<UUID, UUID> sessionCourseMap = new HashMap<>();
        publishedEndSem.forEach(s -> sessionCourseMap.put(s.getId(), s.getCourseId()));

        for (var entry : marksByStudent.entrySet()) {
            UUID studentId = entry.getKey();
            BigDecimal totalCredits = BigDecimal.ZERO;
            BigDecimal earnedCredits = BigDecimal.ZERO;
            BigDecimal weightedPoints = BigDecimal.ZERO;
            int arrears = 0;

            for (ExamMarkEntity m : entry.getValue()) {
                BigDecimal credits = courseCredits.getOrDefault(sessionCourseMap.get(m.getExamSessionId()), BigDecimal.ZERO);
                totalCredits = totalCredits.add(credits);
                if (m.isArrear()) {
                    arrears++;
                } else {
                    earnedCredits = earnedCredits.add(credits);
                    weightedPoints = weightedPoints.add(credits.multiply(m.getGradePoint()));
                }
            }

            BigDecimal sgpa = totalCredits.compareTo(BigDecimal.ZERO) > 0
                    ? weightedPoints.divide(totalCredits, 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            StudentCgpaSummaryEntity summary = cgpaRepo
                    .findByCollegeIdAndStudentIdAndSemesterId(collegeId, studentId, semesterId)
                    .orElseGet(() -> new StudentCgpaSummaryEntity(collegeId, studentId, semesterId));

            // Cumulative CGPA across all recorded semesters for this student
            List<StudentCgpaSummaryEntity> history = cgpaRepo
                    .findByCollegeIdAndStudentIdOrderByCalculatedAtAsc(collegeId, studentId);
            BigDecimal cumCredits = totalCredits;
            BigDecimal cumWeighted = sgpa.multiply(totalCredits);
            for (StudentCgpaSummaryEntity h : history) {
                if (!h.getSemesterId().equals(semesterId)) {
                    cumCredits = cumCredits.add(h.getTotalCredits());
                    cumWeighted = cumWeighted.add(h.getSgpa().multiply(h.getTotalCredits()));
                }
            }
            BigDecimal cgpa = cumCredits.compareTo(BigDecimal.ZERO) > 0
                    ? cumWeighted.divide(cumCredits, 2, RoundingMode.HALF_UP)
                    : sgpa;

            summary.updateMetrics(totalCredits, earnedCredits, sgpa, cgpa, arrears);
            cgpaRepo.save(summary);
        }
    }

    private GradeResult computeGrade(BigDecimal marks, BigDecimal maxMarks, BigDecimal passMarks, boolean absent) {
        if (absent || marks.compareTo(passMarks) < 0) {
            return new GradeResult(absent ? "AB" : "U", BigDecimal.ZERO, true);
        }
        double pct = marks.divide(maxMarks, 4, RoundingMode.HALF_UP).doubleValue() * 100.0;
        if (pct >= 91) return new GradeResult("O", BigDecimal.valueOf(10.0), false);
        if (pct >= 81) return new GradeResult("A+", BigDecimal.valueOf(9.0), false);
        if (pct >= 71) return new GradeResult("A", BigDecimal.valueOf(8.0), false);
        if (pct >= 61) return new GradeResult("B+", BigDecimal.valueOf(7.0), false);
        if (pct >= 50) return new GradeResult("B", BigDecimal.valueOf(6.0), false);
        return new GradeResult("C", BigDecimal.valueOf(5.0), false);
    }

    private record GradeResult(String letter, BigDecimal point, boolean arrear) {}
}