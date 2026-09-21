package com.quinvoracode.iecmcr.attendance.entity;

import com.quinvoracode.iecmcr.academic.entity.AcademicYear;
import com.quinvoracode.iecmcr.shared.domain.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "attendance_settings")
public class AttendanceSettings extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false, unique = true)
    private AcademicYear academicYear;

    @Column(name = "late_tolerance_minutes", nullable = false)
    private Integer lateToleranceMinutes;

    @Column(name = "edit_window_minutes", nullable = false)
    private Integer editWindowMinutes;

    @Column(name = "post_window_edit_limit", nullable = false)
    private Integer postWindowEditLimit;

    @Column(name = "allow_backdated_sessions", nullable = false)
    private boolean allowBackdatedSessions;

    @Column(name = "backdate_limit_days", nullable = false)
    private Integer backdateLimitDays;
}
