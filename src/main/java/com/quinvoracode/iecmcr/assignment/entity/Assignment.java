package com.quinvoracode.iecmcr.assignment.entity;

import com.quinvoracode.iecmcr.academic.entity.AcademicPeriod;
import com.quinvoracode.iecmcr.academic.entity.CourseAssignment;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentStatus;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentType;
import com.quinvoracode.iecmcr.shared.domain.AuditableEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "assignments")
public class Assignment extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "course_assignment_id", nullable = false)
    private CourseAssignment courseAssignment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "academic_period_id")
    private AcademicPeriod academicPeriod;

    @Column(name = "title", nullable = false, length = 160)
    private String title;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private AssignmentType type;

    @Column(name = "max_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal maxScore;

    @Column(name = "start_date", nullable = false)
    private OffsetDateTime startDate;

    @Column(name = "due_date", nullable = false)
    private OffsetDateTime dueDate;

    @Column(name = "allow_late", nullable = false)
    private boolean allowLate;

    @Column(name = "late_penalty_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal latePenaltyPercent;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AssignmentStatus status;

    @Column(name = "published_at")
    private OffsetDateTime publishedAt;

    /** Momento en el que el trabajo se publica solo; null si se publica manualmente. */
    @Column(name = "scheduled_at")
    private OffsetDateTime scheduledAt;

    @Builder.Default
    @OneToMany(mappedBy = "assignment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AssignmentAttachment> attachments = new ArrayList<>();

    public boolean isOpenForSubmission(OffsetDateTime moment) {
        if (status != AssignmentStatus.PUBLISHED) {
            return false;
        }
        if (moment.isBefore(startDate)) {
            return false;
        }
        return allowLate || !moment.isAfter(dueDate);
    }
}
