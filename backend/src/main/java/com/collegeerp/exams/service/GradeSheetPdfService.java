package com.collegeerp.exams.service;

import com.collegeerp.academics.domain.CourseEntity;
import com.collegeerp.academics.repository.CourseRepository;
import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.tenant.TenantContext;
import com.collegeerp.exams.dto.ExamDtos.CourseResultItem;
import com.collegeerp.exams.dto.ExamDtos.StudentExamSummaryResponse;
import com.collegeerp.students.domain.StudentEntity;
import com.collegeerp.students.repository.StudentRepository;
import com.collegeerp.tenant.domain.CollegeEntity;
import com.collegeerp.tenant.repository.CollegeRepository;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class GradeSheetPdfService {

    private final ExamEngineService examEngineService;
    private final StudentRepository studentRepository;
    private final CollegeRepository collegeRepository;
    private final CourseRepository courseRepository;

    public GradeSheetPdfService(
            ExamEngineService examEngineService,
            StudentRepository studentRepository,
            CollegeRepository collegeRepository,
            CourseRepository courseRepository) {
        this.examEngineService = examEngineService;
        this.studentRepository = studentRepository;
        this.collegeRepository = collegeRepository;
        this.courseRepository = courseRepository;
    }

    @Transactional(readOnly = true)
    public byte[] generateGradeSheetPdf(UUID studentId, boolean publishedOnly) {
        UUID collegeId = TenantContext.requireCollegeId();

        CollegeEntity college = collegeRepository.findById(collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("College not found"));
        StudentEntity student = studentRepository.findByIdAndCollegeId(studentId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        StudentExamSummaryResponse summary = examEngineService.getStudentSummary(studentId, publishedOnly);
        if (summary.results().isEmpty()) {
            throw new BusinessRuleException("NO_PUBLISHED_RESULTS", "No exam results available for grade sheet generation.");
        }

        Map<UUID, CourseEntity> coursesById = new HashMap<>();
        for (CourseResultItem item : summary.results()) {
            courseRepository.findByIdAndCollegeId(item.courseId(), collegeId)
                    .ifPresent(c -> coursesById.put(c.getId(), c));
        }

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 40, 40);
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD, new Color(11, 43, 38));
            Font subtitleFont = new Font(Font.HELVETICA, 11, Font.BOLD, Color.DARK_GRAY);
            Font labelFont = new Font(Font.HELVETICA, 9, Font.BOLD, Color.DARK_GRAY);
            Font valueFont = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.BLACK);
            Font headerFont = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);

            Paragraph header = new Paragraph(college.getName().toUpperCase(), titleFont);
            header.setAlignment(Element.ALIGN_CENTER);
            document.add(header);

            Paragraph sub = new Paragraph("OFFICIAL SEMESTER GRADE SHEET (" + college.getCode() + ")", subtitleFont);
            sub.setAlignment(Element.ALIGN_CENTER);
            sub.setSpacingAfter(14);
            document.add(sub);

            PdfPTable meta = new PdfPTable(4);
            meta.setWidthPercentage(100);
            meta.setSpacingAfter(14);
            addMetaCell(meta, "Student Name", labelFont, valueFont, student.getFullName());
            addMetaCell(meta, "Reg. Number", labelFont, valueFont, student.getRegNo());
            addMetaCell(meta, "Section", labelFont, valueFont, student.getSection());
            addMetaCell(meta, "Roll Number", labelFont, valueFont, student.getRollNo() != null ? student.getRollNo() : "-");
            document.add(meta);

            PdfPTable table = new PdfPTable(new float[]{1.6f, 3.2f, 1.4f, 1.3f, 1.0f, 1.0f, 1.1f});
            table.setWidthPercentage(100);
            table.setSpacingAfter(16);

            String[] cols = {"Course Code", "Course Title", "Exam", "Marks", "Grade", "Points", "Status"};
            for (String col : cols) {
                PdfPCell cell = new PdfPCell(new Phrase(col, headerFont));
                cell.setBackgroundColor(new Color(11, 43, 38));
                cell.setPadding(6);
                table.addCell(cell);
            }

            for (CourseResultItem item : summary.results()) {
                CourseEntity c = coursesById.get(item.courseId());
                table.addCell(new Phrase(c != null ? c.getCourseCode() : "-", valueFont));
                table.addCell(new Phrase(c != null ? c.getCourseName() : item.title(), valueFont));
                table.addCell(new Phrase(item.examType(), valueFont));
                table.addCell(new Phrase(item.marksObtained() + " / " + item.maxMarks(), valueFont));
                table.addCell(new Phrase(item.gradeLetter() != null ? item.gradeLetter() : "-", valueFont));
                table.addCell(new Phrase(item.gradePoint() != null ? item.gradePoint().toPlainString() : "-", valueFont));
                table.addCell(new Phrase(item.arrear() ? "ARREAR" : "PASS", valueFont));
            }
            document.add(table);

            PdfPTable totals = new PdfPTable(3);
            totals.setWidthPercentage(100);
            totals.setSpacingAfter(28);
            addMetaCell(totals, "Latest SGPA", labelFont, valueFont, summary.latestSgpa().toPlainString());
            addMetaCell(totals, "Cumulative CGPA", labelFont, valueFont, summary.cgpa().toPlainString());
            addMetaCell(totals, "Active Arrears", labelFont, valueFont, String.valueOf(summary.activeArrears()));
            document.add(totals);

            Paragraph stamp = new Paragraph("Verified & Published by Controller of Examinations (CoE)", labelFont);
            stamp.setAlignment(Element.ALIGN_RIGHT);
            document.add(stamp);

            document.close();
            return out.toByteArray();
        } catch (BusinessRuleException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessRuleException("PDF_GENERATION_FAILED", "Failed to generate grade sheet PDF: " + e.getMessage());
        }
    }

    private void addMetaCell(PdfPTable table, String label, Font labelFont, Font valueFont, String value) {
        PdfPCell cell = new PdfPCell();
        cell.setPadding(6);
        cell.addElement(new Phrase(label + "\n", labelFont));
        cell.addElement(new Phrase(value != null ? value : "-", valueFont));
        table.addCell(cell);
    }
}
