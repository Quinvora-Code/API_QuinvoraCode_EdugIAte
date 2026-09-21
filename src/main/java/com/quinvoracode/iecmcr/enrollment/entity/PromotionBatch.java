package com.quinvoracode.iecmcr.enrollment.entity;

import com.quinvoracode.iecmcr.academic.entity.AcademicYear;
import com.quinvoracode.iecmcr.academic.entity.Section;
import com.quinvoracode.iecmcr.identity.entity.User;
import com.quinvoracode.iecmcr.shared.domain.TimestampedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "promotion_batches")
public class PromotionBatch extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "source_academic_year_id", nullable = false)
    private AcademicYear sourceAcademicYear;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "target_academic_year_id", nullable = false)
    private AcademicYear targetAcademicYear;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "source_section_id", nullable = false)
    private Section sourceSection;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "target_section_id", nullable = false)
    private Section targetSection;

    @Column(name = "promoted_count", nullable = false)
    private Integer promotedCount;

    @Column(name = "retained_count", nullable = false)
    private Integer retainedCount;

    @Column(name = "notes", length = 400)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "executed_by")
    private User executedBy;

    @Column(name = "executed_at", nullable = false)
    private OffsetDateTime executedAt;
}
