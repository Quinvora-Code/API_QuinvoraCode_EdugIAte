package com.quinvoracode.iecmcr.schedule.repository;

import com.quinvoracode.iecmcr.schedule.entity.ScheduleSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

@Repository
public interface ScheduleSlotRepository extends JpaRepository<ScheduleSlot, Long> {

    @Query("""
            SELECT sl FROM ScheduleSlot sl
            JOIN FETCH sl.courseAssignment ca
            JOIN FETCH ca.course
            JOIN FETCH ca.teacher t JOIN FETCH t.person
            JOIN FETCH ca.section s JOIN FETCH s.grade
            WHERE s.id = :sectionId AND sl.active = TRUE
            ORDER BY sl.dayOfWeek ASC, sl.startTime ASC
            """)
    List<ScheduleSlot> findBySection(Long sectionId);

    @Query("""
            SELECT sl FROM ScheduleSlot sl
            JOIN FETCH sl.courseAssignment ca
            JOIN FETCH ca.course
            JOIN FETCH ca.section s JOIN FETCH s.grade
            WHERE ca.teacher.id = :teacherId
              AND s.academicYear.id = :academicYearId
              AND sl.active = TRUE
            ORDER BY sl.dayOfWeek ASC, sl.startTime ASC
            """)
    List<ScheduleSlot> findByTeacherAndYear(Long teacherId, Long academicYearId);

    @Query("""
            SELECT sl FROM ScheduleSlot sl
            JOIN FETCH sl.courseAssignment ca
            JOIN FETCH ca.course
            JOIN FETCH ca.section s JOIN FETCH s.grade
            WHERE ca.teacher.id = :teacherId
              AND sl.dayOfWeek = :day
              AND s.academicYear.id = :academicYearId
              AND sl.active = TRUE
            ORDER BY sl.startTime ASC
            """)
    List<ScheduleSlot> findByTeacherAndDay(Long teacherId, DayOfWeek day, Long academicYearId);

    @Query("""
            SELECT sl FROM ScheduleSlot sl
            JOIN sl.courseAssignment ca
            WHERE ca.section.id = :sectionId
              AND sl.dayOfWeek = :day
              AND sl.active = TRUE
              AND sl.startTime < :endTime AND :startTime < sl.endTime
              AND (:excludeId IS NULL OR sl.id <> :excludeId)
            """)
    List<ScheduleSlot> findSectionOverlaps(Long sectionId, DayOfWeek day, LocalTime startTime, LocalTime endTime, Long excludeId);

    @Query("""
            SELECT sl FROM ScheduleSlot sl
            JOIN sl.courseAssignment ca
            JOIN ca.section s
            WHERE ca.teacher.id = :teacherId
              AND s.academicYear.id = :academicYearId
              AND sl.dayOfWeek = :day
              AND sl.active = TRUE
              AND sl.startTime < :endTime AND :startTime < sl.endTime
              AND (:excludeId IS NULL OR sl.id <> :excludeId)
            """)
    List<ScheduleSlot> findTeacherOverlaps(Long teacherId, Long academicYearId, DayOfWeek day, LocalTime startTime, LocalTime endTime, Long excludeId);

    List<ScheduleSlot> findByCourseAssignmentIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(Long courseAssignmentId);

    /**
     * Baja logica de los bloques de un curso. Se conservan porque las sesiones de asistencia ya tomadas
     * los referencian; borrarlos fallaba con una violacion de llave foranea.
     */
    @Modifying
    @Query("UPDATE ScheduleSlot sl SET sl.active = FALSE WHERE sl.courseAssignment.id = :courseAssignmentId AND sl.active = TRUE")
    int deactivateByCourseAssignmentId(Long courseAssignmentId);
}
