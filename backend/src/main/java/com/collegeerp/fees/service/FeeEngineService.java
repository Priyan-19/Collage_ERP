package com.collegeerp.fees.service;

import com.collegeerp.academics.repository.BatchRepository;
import com.collegeerp.academics.repository.ProgramRepository;
import com.collegeerp.academics.repository.SemesterRepository;
import com.collegeerp.auth.domain.UserRole;
import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.security.UserPrincipal;
import com.collegeerp.common.tenant.TenantContext;
import com.collegeerp.fees.domain.FeeStructureEntity;
import com.collegeerp.fees.domain.ScholarshipEntity;
import com.collegeerp.fees.domain.StudentFeeInvoiceEntity;
import com.collegeerp.fees.dto.FeeDtos.*;
import com.collegeerp.fees.repository.FeeStructureRepository;
import com.collegeerp.fees.repository.ScholarshipRepository;
import com.collegeerp.fees.repository.StudentFeeInvoiceRepository;
import com.collegeerp.students.repository.StudentRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@Service
public class FeeEngineService {

    private static final BigDecimal HUNDRED = new BigDecimal("100.00");

    private final FeeStructureRepository structureRepository;
    private final ScholarshipRepository scholarshipRepository;
    private final StudentFeeInvoiceRepository invoiceRepository;
    private final ProgramRepository programRepository;
    private final BatchRepository batchRepository;
    private final SemesterRepository semesterRepository;
    private final StudentRepository studentRepository;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public FeeEngineService(
            FeeStructureRepository structureRepository,
            ScholarshipRepository scholarshipRepository,
            StudentFeeInvoiceRepository invoiceRepository,
            ProgramRepository programRepository,
            BatchRepository batchRepository,
            SemesterRepository semesterRepository,
            StudentRepository studentRepository,
            JdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper) {
        this.structureRepository = structureRepository;
        this.scholarshipRepository = scholarshipRepository;
        this.invoiceRepository = invoiceRepository;
        this.programRepository = programRepository;
        this.batchRepository = batchRepository;
        this.semesterRepository = semesterRepository;
        this.studentRepository = studentRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<FeeStructureResponse> listStructures(UUID batchId, UUID semesterId) {
        UUID collegeId = TenantContext.requireCollegeId();
        return structureRepository.findAllByCollegeIdOrderByFeeHeadAscTitleAsc(collegeId).stream()
                .filter(s -> batchId == null || batchId.equals(s.getBatchId()))
                .filter(s -> semesterId == null || semesterId.equals(s.getSemesterId()))
                .map(this::toStructureResponse)
                .toList();
    }

    @Transactional
    public FeeStructureResponse createStructure(CreateFeeStructureRequest request, UserPrincipal principal) {
        requireAccountsRole(principal);
        UUID collegeId = TenantContext.requireCollegeId();
        programRepository.findByIdAndCollegeId(request.programId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Program not found."));
        batchRepository.findByIdAndCollegeId(request.batchId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found."));
        semesterRepository.findByIdAndCollegeId(request.semesterId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found."));

        FeeStructureEntity entity = new FeeStructureEntity(
                collegeId,
                request.programId(),
                request.batchId(),
                request.semesterId(),
                request.feeHead(),
                request.title(),
                request.amount().setScale(2, RoundingMode.HALF_UP),
                request.dueDate());
        return toStructureResponse(structureRepository.save(entity));
    }

    @Transactional
    public void deleteStructure(UUID id, UserPrincipal principal) {
        requireAccountsRole(principal);
        UUID collegeId = TenantContext.requireCollegeId();
        FeeStructureEntity entity = structureRepository.findByIdAndCollegeId(id, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Fee structure not found."));
        structureRepository.delete(entity);
    }

    @Transactional(readOnly = true)
    public List<ScholarshipResponse> listScholarships(UUID semesterId) {
        UUID collegeId = TenantContext.requireCollegeId();
        Map<UUID, String[]> studentLookup = loadStudentLookup(collegeId);
        return scholarshipRepository.findAllByCollegeIdOrderByCreatedAtDesc(collegeId).stream()
                .filter(s -> semesterId == null || semesterId.equals(s.getSemesterId()))
                .map(s -> {
                    String[] info = studentLookup.getOrDefault(s.getStudentId(), new String[] { "", "" });
                    return new ScholarshipResponse(
                            s.getId(),
                            s.getStudentId(),
                            info[0],
                            info[1],
                            s.getSemesterId(),
                            s.getScholarshipType(),
                            s.getTitle(),
                            s.getDiscountType(),
                            s.getDiscountValue(),
                            s.getCreatedAt());
                })
                .toList();
    }

    @Transactional
    public ScholarshipResponse createScholarship(CreateScholarshipRequest request, UserPrincipal principal) {
        requireAccountsRole(principal);
        UUID collegeId = TenantContext.requireCollegeId();
        var student = studentRepository.findByIdAndCollegeId(request.studentId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        semesterRepository.findByIdAndCollegeId(request.semesterId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found."));

        if ("PERCENTAGE".equalsIgnoreCase(request.discountType())
                && request.discountValue().compareTo(HUNDRED) > 0) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PERCENTAGE",
                    "Percentage scholarship cannot exceed 100%.");
        }

        ScholarshipEntity entity = new ScholarshipEntity(
                collegeId,
                request.studentId(),
                request.semesterId(),
                request.scholarshipType(),
                request.title(),
                request.discountType(),
                request.discountValue().setScale(2, RoundingMode.HALF_UP));

        ScholarshipEntity saved = scholarshipRepository.save(entity);
        return new ScholarshipResponse(
                saved.getId(),
                saved.getStudentId(),
                student.getRegNo(),
                student.getFullName(),
                saved.getSemesterId(),
                saved.getScholarshipType(),
                saved.getTitle(),
                saved.getDiscountType(),
                saved.getDiscountValue(),
                saved.getCreatedAt());
    }

    @Transactional
    public void deleteScholarship(UUID id, UserPrincipal principal) {
        requireAccountsRole(principal);
        UUID collegeId = TenantContext.requireCollegeId();
        ScholarshipEntity entity = scholarshipRepository.findByIdAndCollegeId(id, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Scholarship not found."));
        scholarshipRepository.delete(entity);
    }

    @Transactional(readOnly = true)
    public List<StudentInvoiceResponse> listInvoices(UUID semesterId, String status) {
        UUID collegeId = TenantContext.requireCollegeId();
        Map<UUID, String[]> studentLookup = loadStudentLookup(collegeId);
        return invoiceRepository.findAllByCollegeIdOrderByCreatedAtDesc(collegeId).stream()
                .filter(inv -> semesterId == null || semesterId.equals(inv.getSemesterId()))
                .filter(inv -> status == null || status.isBlank() || status.equalsIgnoreCase(inv.getStatus()))
                .map(inv -> {
                    String[] info = studentLookup.getOrDefault(inv.getStudentId(), new String[] { "", "" });
                    return new StudentInvoiceResponse(
                            inv.getId(),
                            inv.getInvoiceNumber(),
                            inv.getStudentId(),
                            info[0],
                            info[1],
                            inv.getSemesterId(),
                            inv.getGrossAmount(),
                            inv.getScholarshipDiscount(),
                            inv.getNetAmount(),
                            inv.getPaidAmount(),
                            inv.getStatus(),
                            inv.getDueDate(),
                            inv.getLineItemsJson(),
                            inv.getCreatedAt());
                })
                .toList();
    }

    @Transactional
    public BatchInvoiceGenerationResponse generateBatchInvoices(GenerateInvoicesRequest request, UserPrincipal principal) {
        requireAccountsRole(principal);
        UUID collegeId = TenantContext.requireCollegeId();

        List<FeeStructureEntity> structures = structureRepository
                .findAllByCollegeIdAndProgramIdAndBatchIdAndSemesterIdOrderByFeeHeadAsc(
                        collegeId, request.programId(), request.batchId(), request.semesterId());

        if (structures.isEmpty()) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "NO_FEE_STRUCTURES",
                    "No fee structures configured for the selected Program, Batch, and Semester.");
        }

        BigDecimal grossAmount = structures.stream()
                .map(FeeStructureEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        LocalDate dueDate = structures.stream()
                .map(FeeStructureEntity::getDueDate)
                .max(LocalDate::compareTo)
                .orElse(LocalDate.now().plusDays(30));

        String lineItemsJson = serializeLineItems(structures);

        Integer semNumber = jdbcTemplate.queryForObject(
                "SELECT semester_number FROM semesters WHERE id = ? AND college_id = ?",
                Integer.class,
                request.semesterId(), collegeId);
        int semNum = semNumber != null ? semNumber : 1;

        List<Map<String, Object>> students = jdbcTemplate.queryForList(
                """
                        SELECT st.id, st.reg_no
                        FROM students st
                        JOIN departments d ON d.id = st.department_id
                        WHERE st.college_id = ?
                          AND d.program_id = ?
                          AND st.batch_id = ?
                          AND st.current_semester_id = ?
                        ORDER BY st.reg_no ASC
                        """,
                collegeId, request.programId(), request.batchId(), request.semesterId());

        Map<UUID, List<ScholarshipEntity>> scholarshipsByStudent = new HashMap<>();
        for (ScholarshipEntity sc : scholarshipRepository.findAllByCollegeIdAndSemesterId(collegeId,
                request.semesterId())) {
            scholarshipsByStudent.computeIfAbsent(sc.getStudentId(), k -> new ArrayList<>()).add(sc);
        }

        int createdCount = 0;
        int updatedCount = 0;
        BigDecimal totalNetBilled = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (Map<String, Object> row : students) {
            UUID studentId = (UUID) row.get("id");
            String regNo = String.valueOf(row.get("reg_no"));

            BigDecimal discount = computeDiscount(
                    grossAmount,
                    scholarshipsByStudent.getOrDefault(studentId, List.of()));
            BigDecimal netAmount = grossAmount.subtract(discount).setScale(2, RoundingMode.HALF_UP);
            totalNetBilled = totalNetBilled.add(netAmount);

            Optional<StudentFeeInvoiceEntity> existingOpt = invoiceRepository
                    .findByCollegeIdAndStudentIdAndSemesterId(collegeId, studentId, request.semesterId());

            if (existingOpt.isPresent()) {
                StudentFeeInvoiceEntity existing = existingOpt.get();
                existing.recalculateAmounts(grossAmount, discount, netAmount, dueDate, lineItemsJson);
                invoiceRepository.save(existing);
                updatedCount++;
            } else {
                String invoiceNo = "INV-S" + semNum + "-" + regNo;
                invoiceRepository.save(new StudentFeeInvoiceEntity(
                        collegeId,
                        invoiceNo,
                        studentId,
                        request.semesterId(),
                        grossAmount,
                        discount,
                        netAmount,
                        dueDate,
                        lineItemsJson));
                createdCount++;
            }
        }

        return new BatchInvoiceGenerationResponse(students.size(), createdCount, updatedCount, totalNetBilled);
    }

    public static BigDecimal computeDiscount(BigDecimal grossAmount, List<ScholarshipEntity> scholarships) {
        BigDecimal totalDiscount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (ScholarshipEntity sc : scholarships) {
            if ("FIXED".equalsIgnoreCase(sc.getDiscountType())) {
                totalDiscount = totalDiscount.add(sc.getDiscountValue());
            } else if ("PERCENTAGE".equalsIgnoreCase(sc.getDiscountType())) {
                BigDecimal pctDiscount = grossAmount
                        .multiply(sc.getDiscountValue())
                        .divide(HUNDRED, 2, RoundingMode.HALF_UP);
                totalDiscount = totalDiscount.add(pctDiscount);
            }
        }
        return totalDiscount.min(grossAmount).setScale(2, RoundingMode.HALF_UP);
    }

    private String serializeLineItems(List<FeeStructureEntity> structures) {
        List<Map<String, Object>> items = structures.stream()
                .map(s -> Map.<String, Object>of(
                        "feeHead", s.getFeeHead(),
                        "title", s.getTitle(),
                        "amount", s.getAmount()))
                .toList();
        try {
            return objectMapper.writeValueAsString(items);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }

    private Map<UUID, String[]> loadStudentLookup(UUID collegeId) {
        Map<UUID, String[]> map = new HashMap<>();
        jdbcTemplate.query(
                "SELECT id, reg_no, full_name FROM students WHERE college_id = ?",
                rs -> {
                    map.put(
                            UUID.fromString(rs.getString("id")),
                            new String[] { rs.getString("reg_no"), rs.getString("full_name") });
                },
                collegeId);
        return map;
    }

    private void requireAccountsRole(UserPrincipal principal) {
        if (principal == null || principal.role() != UserRole.ACCOUNTS) {
            throw new AccessDeniedException("Only Accounts Department staff can perform fee updates or collection operations.");
        }
    }

    private FeeStructureResponse toStructureResponse(FeeStructureEntity s) {
        return new FeeStructureResponse(
                s.getId(),
                s.getCollegeId(),
                s.getProgramId(),
                s.getBatchId(),
                s.getSemesterId(),
                s.getFeeHead(),
                s.getTitle(),
                s.getAmount(),
                s.getDueDate(),
                s.getCreatedAt());
    }
}