package com.collegeerp.students.service;

import com.collegeerp.academics.domain.BatchEntity;
import com.collegeerp.academics.domain.DepartmentEntity;
import com.collegeerp.academics.domain.SemesterEntity;
import com.collegeerp.academics.repository.BatchRepository;
import com.collegeerp.academics.repository.DepartmentRepository;
import com.collegeerp.academics.repository.SemesterRepository;
import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.tenant.TenantContext;
import com.collegeerp.students.dto.StudentDtos.BulkImportReport;
import com.collegeerp.students.dto.StudentDtos.ImportRowError;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class StudentBulkImportService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+]?[0-9]{10,15}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final DepartmentRepository departmentRepository;
    private final BatchRepository batchRepository;
    private final SemesterRepository semesterRepository;
    private final JdbcTemplate jdbcTemplate;

    public StudentBulkImportService(
            DepartmentRepository departmentRepository,
            BatchRepository batchRepository,
            SemesterRepository semesterRepository,
            JdbcTemplate jdbcTemplate) {
        this.departmentRepository = departmentRepository;
        this.batchRepository = batchRepository;
        this.semesterRepository = semesterRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public BulkImportReport importStudents(MultipartFile file) {
        long startNs = System.nanoTime();
        UUID collegeId = TenantContext.requireCollegeId();

        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException(HttpStatus.BAD_REQUEST, "EMPTY_FILE", "Uploaded file is empty.");
        }

        String filename = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase() : "";
        List<RawRow> rawRows;
        try {
            if (filename.endsWith(".csv")) {
                rawRows = parseCsv(file.getInputStream());
            } else if (filename.endsWith(".xlsx") || filename.endsWith(".xls")) {
                rawRows = parseExcel(file.getInputStream());
            } else {
                throw new BusinessRuleException(
                        HttpStatus.BAD_REQUEST,
                        "UNSUPPORTED_FORMAT",
                        "Only .csv, .xlsx, and .xls files are supported.");
            }
        } catch (BusinessRuleException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "PARSE_ERROR",
                    "Failed to parse uploaded file: " + ex.getMessage());
        }

        // Pre-load college hierarchy into memory for O(1) lookup
        Map<String, DepartmentEntity> deptMap = new HashMap<>();
        for (DepartmentEntity d : departmentRepository.findAllByCollegeIdOrderByCodeAsc(collegeId)) {
            deptMap.put(d.getCode().trim().toUpperCase(), d);
            deptMap.put(d.getName().trim().toUpperCase(), d);
        }

        Map<String, BatchEntity> batchMap = new HashMap<>();
        for (BatchEntity b : batchRepository.findAllByCollegeIdOrderByStartYearDescNameAsc(collegeId)) {
            batchMap.put(b.getName().trim().toUpperCase(), b);
        }

        Map<UUID, Map<Integer, SemesterEntity>> semMap = new HashMap<>();
        for (SemesterEntity s : semesterRepository.findAllByCollegeIdOrderBySemesterNumberAsc(collegeId)) {
            semMap.computeIfAbsent(s.getBatchId(), k -> new HashMap<>()).put(s.getSemesterNumber(), s);
        }

        Set<String> existingRegNos = new HashSet<>(jdbcTemplate.queryForList(
                "SELECT UPPER(reg_no) FROM students WHERE college_id = ?",
                String.class,
                collegeId));

        Map<String, UUID> parentUserByPhone = new HashMap<>();
        jdbcTemplate.query(
                "SELECT id, phone FROM users WHERE college_id = ? AND role = 'PARENT' AND phone IS NOT NULL",
                rs -> {
                    parentUserByPhone.put(rs.getString("phone"), UUID.fromString(rs.getString("id")));
                },
                collegeId);

        Set<String> existingParentEmails = new HashSet<>(jdbcTemplate.queryForList(
                "SELECT LOWER(email) FROM users WHERE college_id = ? AND email IS NOT NULL",
                String.class,
                collegeId));

        List<ImportRowError> errors = new ArrayList<>();
        List<Object[]> newUsersBatch = new ArrayList<>();
        List<Object[]> newParentsBatch = new ArrayList<>();
        List<Object[]> newStudentsBatch = new ArrayList<>();
        List<Object[]> newLinksBatch = new ArrayList<>();

        for (RawRow row : rawRows) {
            String regNo = clean(row.regNo).toUpperCase();
            String rollNo = clean(row.rollNo).toUpperCase();
            String fullName = clean(row.name);
            String deptKey = clean(row.dept).toUpperCase();
            String batchKey = clean(row.batch).toUpperCase();
            String semStr = clean(row.sem);
            String section = clean(row.section).isEmpty() ? "A" : clean(row.section).toUpperCase();
            String phone = clean(row.parentPhone).replaceAll("[\\s-]", "");
            String email = clean(row.email).toLowerCase();

            if (regNo.isEmpty()) {
                errors.add(new ImportRowError(row.rowNumber, "", "RegNo is required"));
                continue;
            }
            if (existingRegNos.contains(regNo)) {
                errors.add(new ImportRowError(row.rowNumber, regNo, "Duplicate RegNo already exists"));
                continue;
            }
            if (fullName.isEmpty()) {
                errors.add(new ImportRowError(row.rowNumber, regNo, "Student Name is required"));
                continue;
            }
            DepartmentEntity dept = deptMap.get(deptKey);
            if (dept == null) {
                errors.add(new ImportRowError(row.rowNumber, regNo, "Unknown Department: " + row.dept));
                continue;
            }
            BatchEntity batch = batchMap.get(batchKey);
            if (batch == null) {
                errors.add(new ImportRowError(row.rowNumber, regNo, "Unknown Batch: " + row.batch));
                continue;
            }
            int semNum;
            try {
                semNum = Integer.parseInt(semStr);
            } catch (NumberFormatException e) {
                errors.add(new ImportRowError(row.rowNumber, regNo, "Invalid Semester number: " + row.sem));
                continue;
            }
            SemesterEntity semester = semMap.getOrDefault(batch.getId(), Map.of()).get(semNum);
            if (semester == null) {
                errors.add(new ImportRowError(row.rowNumber, regNo,
                        "Semester " + semNum + " not configured for batch " + batch.getName()));
                continue;
            }
            if (phone.isEmpty() || !PHONE_PATTERN.matcher(phone).matches()) {
                errors.add(new ImportRowError(row.rowNumber, regNo, "Invalid ParentPhone: " + row.parentPhone));
                continue;
            }
            if (!email.isEmpty() && !EMAIL_PATTERN.matcher(email).matches()) {
                errors.add(new ImportRowError(row.rowNumber, regNo, "Invalid Email format: " + row.email));
                continue;
            }

            existingRegNos.add(regNo);
            UUID studentId = UUID.randomUUID();
            newStudentsBatch.add(new Object[] {
                    studentId,
                    collegeId,
                    regNo,
                    rollNo.isEmpty() ? null : rollNo,
                    fullName,
                    dept.getId(),
                    batch.getId(),
                    semester.getId(),
                    section.length() > 10 ? section.substring(0, 10) : section
            });

            UUID parentUserId = parentUserByPhone.get(phone);
            if (parentUserId == null) {
                parentUserId = UUID.randomUUID();
                parentUserByPhone.put(phone, parentUserId);
                String safeEmail = (!email.isEmpty() && existingParentEmails.add(email)) ? email : null;
                newUsersBatch.add(new Object[] {
                        parentUserId,
                        collegeId,
                        "PARENT",
                        "Parent of " + fullName,
                        phone,
                        safeEmail
                });
                newParentsBatch.add(new Object[] {
                        parentUserId,
                        collegeId,
                        phone
                });
            }

            newLinksBatch.add(new Object[] {
                    collegeId,
                    parentUserId,
                    studentId
            });
        }

        if (!newUsersBatch.isEmpty()) {
            jdbcTemplate.batchUpdate(
                    "INSERT INTO users (id, college_id, role, full_name, phone, email, is_active) VALUES (?, ?, ?, ?, ?, ?, true)",
                    newUsersBatch);
            jdbcTemplate.batchUpdate(
                    "INSERT INTO parents (user_id, college_id, primary_phone) VALUES (?, ?, ?) ON CONFLICT DO NOTHING",
                    newParentsBatch);
        }

        if (!newStudentsBatch.isEmpty()) {
            jdbcTemplate.batchUpdate(
                    """
                            INSERT INTO students (id, college_id, reg_no, roll_no, full_name, department_id, batch_id, current_semester_id, section, access_status)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE')
                            """,
                    newStudentsBatch);
            jdbcTemplate.batchUpdate(
                    """
                            INSERT INTO student_parent_map (college_id, parent_user_id, student_id, relationship, is_primary)
                            VALUES (?, ?, ?, 'GUARDIAN', true)
                            ON CONFLICT DO NOTHING
                            """,
                    newLinksBatch);
        }

        long durationMs = (System.nanoTime() - startNs) / 1_000_000;
        return new BulkImportReport(
                rawRows.size(),
                newStudentsBatch.size(),
                errors.size(),
                durationMs,
                errors);
    }

    private List<RawRow> parseCsv(InputStream is) throws Exception {
        List<RawRow> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                CSVParser parser = CSVFormat.DEFAULT.builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .setIgnoreHeaderCase(true)
                        .setTrim(true)
                        .build()
                        .parse(reader)) {
            int rowNum = 1;
            for (CSVRecord record : parser) {
                rowNum++;
                rows.add(new RawRow(
                        rowNum,
                        getCol(record, "RegNo", 0),
                        getCol(record, "RollNo", 1),
                        getCol(record, "Name", 2),
                        getCol(record, "Dept", 3),
                        getCol(record, "Batch", 4),
                        getCol(record, "Sem", 5),
                        record.isMapped("Section") ? record.get("Section") : "A",
                        getCol(record, "ParentPhone", record.isMapped("Section") ? 7 : 6),
                        getCol(record, "Email", record.isMapped("Section") ? 8 : 7)));
            }
        }
        return rows;
    }

    private List<RawRow> parseExcel(InputStream is) throws Exception {
        List<RawRow> rows = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        try (Workbook workbook = WorkbookFactory.create(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> it = sheet.iterator();
            if (!it.hasNext())
                return rows;

            Row headerRow = it.next();
            Map<String, Integer> colIndex = new HashMap<>();
            for (Cell cell : headerRow) {
                colIndex.put(formatter.formatCellValue(cell).trim().toLowerCase(), cell.getColumnIndex());
            }

            boolean hasSection = colIndex.containsKey("section");
            while (it.hasNext()) {
                Row row = it.next();
                int rowNum = row.getRowNum() + 1;
                String regNo = cellVal(row, colIndex.getOrDefault("regno", 0), formatter);
                String rollNo = cellVal(row, colIndex.getOrDefault("rollno", 1), formatter);
                String name = cellVal(row, colIndex.getOrDefault("name", 2), formatter);
                if (regNo.isBlank() && name.isBlank())
                    continue;

                rows.add(new RawRow(
                        rowNum,
                        regNo,
                        rollNo,
                        name,
                        cellVal(row, colIndex.getOrDefault("dept", 3), formatter),
                        cellVal(row, colIndex.getOrDefault("batch", 4), formatter),
                        cellVal(row, colIndex.getOrDefault("sem", 5), formatter),
                        hasSection ? cellVal(row, colIndex.get("section"), formatter) : "A",
                        cellVal(row, colIndex.getOrDefault("parentphone", hasSection ? 7 : 6), formatter),
                        cellVal(row, colIndex.getOrDefault("email", hasSection ? 8 : 7), formatter)));
            }
        }
        return rows;
    }

    private String getCol(CSVRecord record, String header, int fallbackIdx) {
        if (record.isMapped(header))
            return record.get(header);
        return fallbackIdx < record.size() ? record.get(fallbackIdx) : "";
    }

    private String cellVal(Row row, Integer idx, DataFormatter formatter) {
        if (idx == null)
            return "";
        Cell cell = row.getCell(idx);
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }

    private String clean(String val) {
        return val == null ? "" : val.trim();
    }

    private record RawRow(
            int rowNumber,
            String regNo,
            String rollNo,
            String name,
            String dept,
            String batch,
            String sem,
            String section,
            String parentPhone,
            String email) {
    }
}