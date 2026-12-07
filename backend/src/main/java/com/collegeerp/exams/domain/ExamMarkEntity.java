package com.collegeerp.exams.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "exam_marks")
public class ExamMarkEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "exam_session_id", nullable = false)
    private UUID examSessionId;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Column(name = "marks_obtained", nullable = false, precision = 6, scale = 2)
    private BigDecimal marksObtained;

    @Column(name = "is_absent", nullable = false)
    private boolean absent;

    @Column(name = "grade_letter", length = 5)
    private String gradeLetter;

    @Column(name = "grade_point", precision = 4, scale = 2)
    private BigDecimal gradePoint;

    @Column(name = "is_arrear", nullable = false)
    private boolean arrear;

    @Column(name = "remarks", length = 255)
    private String remarks;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ExamMarkEntity() {}

    public ExamMarkEntity(UUID collegeId, UUID examSessionId, UUID studentId,
                          BigDecimal marksObtained, boolean absent, String remarks) {
        this.collegeId = collegeId;
        this.examSessionId = examSessionId;
        this.studentId = studentId;
        this.marksObtained = marksObtained;
        this.absent = absent;
        this.remarks = remarks;
    }

    @PrePersist
    @PreUpdate
    void onUpdate() { this.updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getCollegeId() { return collegeId; }
    public UUID getExamSessionId() { return examSessionId; }
    public UUID getStudentId() { return studentId; }
    public BigDecimal getMarksObtained() { return marksObtained; }
    public boolean isAbsent() { return absent; }
    public String getGradeLetter() { return gradeLetter; }
    public BigDecimal getGradePoint() { return gradePoint; }
    public boolean isArrear() { return arrear; }
    public String getRemarks() { return remarks; }

    public void updateScore(BigDecimal marksObtained, boolean absent, String gradeLetter,
                            BigDecimal gradePoint, boolean arrear, String remarks) {
        this.marksObtained = marksObtained;
        this.absent = absent;
        this.gradeLetter = gradeLetter;
        this.gradePoint = gradePoint;
        this.arrear = arrear;
        this.remarks = remarks;
    }
}