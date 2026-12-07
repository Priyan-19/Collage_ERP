package com.collegeerp.campusdesk.service;

import com.collegeerp.auth.domain.UserEntity;
import com.collegeerp.auth.domain.UserRole;
import com.collegeerp.auth.repository.UserRepository;
import com.collegeerp.campusdesk.domain.GrievanceTicketEntity;
import com.collegeerp.campusdesk.domain.LibraryLoanEntity;
import com.collegeerp.campusdesk.dto.CampusDeskDtos.*;
import com.collegeerp.campusdesk.repository.GrievanceTicketRepository;
import com.collegeerp.campusdesk.repository.LibraryLoanRepository;
import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.security.UserPrincipal;
import com.collegeerp.common.tenant.TenantContext;
import com.collegeerp.notifications.service.NotificationDispatchService;
import com.collegeerp.students.domain.StudentEntity;
import com.collegeerp.students.repository.StudentRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class CampusDeskService {

    private static final BigDecimal DAILY_OVERDUE_FINE = BigDecimal.valueOf(5.00);

    private final LibraryLoanRepository loanRepository;
    private final GrievanceTicketRepository grievanceRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final JdbcTemplate jdbcTemplate;
    private final NotificationDispatchService notificationService;

    public CampusDeskService(
            LibraryLoanRepository loanRepository,
            GrievanceTicketRepository grievanceRepository,
            StudentRepository studentRepository,
            UserRepository userRepository,
            JdbcTemplate jdbcTemplate,
            NotificationDispatchService notificationService) {
        this.loanRepository = loanRepository;
        this.grievanceRepository = grievanceRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.notificationService = notificationService;
    }

    @Transactional
    public LibraryLoanResponse issueBook(IssueBookRequest req) {
        UUID collegeId = TenantContext.requireCollegeId();
        StudentEntity student = studentRepository.findByIdAndCollegeId(req.studentId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        LocalDate issuedDate = req.issuedDate() != null ? req.issuedDate() : LocalDate.now();
        if (req.dueDate().isBefore(issuedDate)) {
            throw new BusinessRuleException("INVALID_DUE_DATE", "dueDate cannot be before issuedDate");
        }

        LibraryLoanEntity saved = loanRepository.save(new LibraryLoanEntity(
                collegeId, student.getId(), req.bookTitle(), req.bookIsbn(), issuedDate, req.dueDate()));
        return toLoanResponse(saved, Map.of(student.getId(), student));
    }

    @Transactional
    public LibraryLoanResponse returnBook(UUID loanId, ReturnBookRequest req) {
        UUID collegeId = TenantContext.requireCollegeId();
        LibraryLoanEntity loan = loanRepository.findByIdAndCollegeId(loanId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Library loan not found"));
        if ("RETURNED".equals(loan.getStatus())) {
            throw new BusinessRuleException("ALREADY_RETURNED", "Book has already been returned.");
        }

        BigDecimal fine = req != null && req.fineAmount() != null ? req.fineAmount() : calculateOverdueFine(loan.getDueDate());
        loan.markReturned(fine);
        LibraryLoanEntity saved = loanRepository.save(loan);

        Map<UUID, StudentEntity> studentMap = new HashMap<>();
        studentRepository.findByIdAndCollegeId(saved.getStudentId(), collegeId)
                .ifPresent(s -> studentMap.put(s.getId(), s));
        return toLoanResponse(saved, studentMap);
    }

    @Transactional(readOnly = true)
    public List<LibraryLoanResponse> listLoans(UUID studentId) {
        UUID collegeId = TenantContext.requireCollegeId();
        List<LibraryLoanEntity> loans = studentId != null
                ? loanRepository.findAllByCollegeIdAndStudentIdOrderByCreatedAtDesc(collegeId, studentId)
                : loanRepository.findAllByCollegeIdOrderByCreatedAtDesc(collegeId);

        Map<UUID, StudentEntity> studentMap = new HashMap<>();
        studentRepository.findAllByCollegeIdOrderByRegNoAsc(collegeId)
                .forEach(s -> studentMap.put(s.getId(), s));

        return loans.stream().map(l -> toLoanResponse(l, studentMap)).toList();
    }

    @Transactional
    public GrievanceResponse createGrievance(CreateGrievanceRequest req, UserPrincipal principal) {
        UUID collegeId = TenantContext.requireCollegeId();
        if (req.studentId() != null) {
            studentRepository.findByIdAndCollegeId(req.studentId(), collegeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        }

        GrievanceTicketEntity saved = grievanceRepository.save(new GrievanceTicketEntity(
                collegeId, req.studentId(), principal.userId(),
                req.category(), req.subject(), req.description()));
        return toGrievanceResponse(saved, loadStudentMap(collegeId), loadUserMap(collegeId));
    }

    @Transactional(readOnly = true)
    public List<GrievanceResponse> listGrievances(UserPrincipal principal) {
        UUID collegeId = TenantContext.requireCollegeId();
        List<GrievanceTicketEntity> tickets = principal.role() == UserRole.PARENT
                ? grievanceRepository.findAllByCollegeIdAndRaisedByUserIdOrderByCreatedAtDesc(collegeId, principal.userId())
                : grievanceRepository.findAllByCollegeIdOrderByCreatedAtDesc(collegeId);

        Map<UUID, StudentEntity> studentMap = loadStudentMap(collegeId);
        Map<UUID, UserEntity> userMap = loadUserMap(collegeId);
        return tickets.stream().map(t -> toGrievanceResponse(t, studentMap, userMap)).toList();
    }

    @Transactional
    public GrievanceResponse resolveGrievance(UUID ticketId, ResolveGrievanceRequest req, UUID resolverId) {
        UUID collegeId = TenantContext.requireCollegeId();
        GrievanceTicketEntity ticket = grievanceRepository.findByIdAndCollegeId(ticketId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Grievance ticket not found"));

        ticket.updateResolution(req.status(), resolverId, req.resolutionNotes());
        GrievanceTicketEntity saved = grievanceRepository.save(ticket);

        if (saved.getStudentId() != null && ("RESOLVED".equals(saved.getStatus()) || "CLOSED".equals(saved.getStatus()))) {
            notificationService.notifyStudentParentsAsync(
                    collegeId,
                    saved.getStudentId(),
                    "GRIEVANCE_UPDATE",
                    "Grievance " + saved.getStatus() + ": " + saved.getSubject(),
                    saved.getResolutionNotes() != null ? saved.getResolutionNotes() : "Your grievance ticket has been updated.");
        }

        return toGrievanceResponse(saved, loadStudentMap(collegeId), loadUserMap(collegeId));
    }

    @Transactional(readOnly = true)
    public List<DirectoryContactResponse> getMentorAndHodDirectory() {
        UUID collegeId = TenantContext.requireCollegeId();
        return jdbcTemplate.query(
                """
                SELECT u.id, u.full_name, u.role, u.email, u.phone,
                       COALESCE(d.name, 'Administration') AS department_name
                FROM users u
                LEFT JOIN departments d ON d.id = u.department_id
                WHERE u.college_id = ? AND u.is_active = true
                  AND u.role IN ('COLLEGE_ADMIN', 'COE', 'HOD', 'FACULTY', 'ACCOUNTS')
                ORDER BY CASE u.role
                           WHEN 'COLLEGE_ADMIN' THEN 0
                           WHEN 'COE' THEN 1
                           WHEN 'HOD' THEN 2
                           WHEN 'FACULTY' THEN 3
                           ELSE 4
                         END, u.full_name ASC
                """,
                (rs, rowNum) -> new DirectoryContactResponse(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("full_name"),
                        rs.getString("role"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getString("department_name")),
                collegeId);
    }

    private BigDecimal calculateOverdueFine(LocalDate dueDate) {
        long overdueDays = ChronoUnit.DAYS.between(dueDate, LocalDate.now());
        if (overdueDays <= 0) return BigDecimal.ZERO;
        return DAILY_OVERDUE_FINE.multiply(BigDecimal.valueOf(overdueDays));
    }

    private Map<UUID, StudentEntity> loadStudentMap(UUID collegeId) {
        Map<UUID, StudentEntity> map = new HashMap<>();
        studentRepository.findAllByCollegeIdOrderByRegNoAsc(collegeId).forEach(s -> map.put(s.getId(), s));
        return map;
    }

    private Map<UUID, UserEntity> loadUserMap(UUID collegeId) {
        Map<UUID, UserEntity> map = new HashMap<>();
        userRepository.findAllByCollegeIdOrderByCreatedAtDesc(collegeId).forEach(u -> map.put(u.getId(), u));
        return map;
    }

    private LibraryLoanResponse toLoanResponse(LibraryLoanEntity l, Map<UUID, StudentEntity> studentMap) {
        StudentEntity st = studentMap.get(l.getStudentId());
        String status = l.getStatus();
        if ("ISSUED".equals(status) && l.getDueDate().isBefore(LocalDate.now())) {
            status = "OVERDUE";
        }
        return new LibraryLoanResponse(
                l.getId(), l.getStudentId(),
                st != null ? st.getRegNo() : "-",
                st != null ? st.getFullName() : "Unknown",
                l.getBookTitle(), l.getBookIsbn(),
                l.getIssuedDate(), l.getDueDate(), l.getReturnedAt(),
                l.getFineAmount(), status);
    }

    private GrievanceResponse toGrievanceResponse(
            GrievanceTicketEntity t,
            Map<UUID, StudentEntity> studentMap,
            Map<UUID, UserEntity> userMap) {
        StudentEntity st = t.getStudentId() != null ? studentMap.get(t.getStudentId()) : null;
        UserEntity raiser = userMap.get(t.getRaisedByUserId());
        return new GrievanceResponse(
                t.getId(), t.getStudentId(),
                st != null ? st.getRegNo() : null,
                st != null ? st.getFullName() : null,
                t.getRaisedByUserId(),
                raiser != null ? raiser.getFullName() : "User",
                t.getCategory(), t.getSubject(), t.getDescription(),
                t.getStatus(), t.getResolutionNotes(), t.getResolvedAt(), t.getCreatedAt());
    }
}
