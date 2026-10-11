package com.quinvoracode.iecmcr.schedule.mapper;

import com.quinvoracode.iecmcr.academic.entity.CourseAssignment;
import com.quinvoracode.iecmcr.schedule.dto.ScheduleDayResponse;
import com.quinvoracode.iecmcr.schedule.dto.ScheduleSlotResponse;
import com.quinvoracode.iecmcr.schedule.entity.ScheduleSlot;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class ScheduleMapper {

    private static final Locale LOCALE = Locale.of("es", "PE");
    private static final List<DayOfWeek> WEEK = List.of(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY);

    public ScheduleSlotResponse toResponse(ScheduleSlot slot) {
        CourseAssignment assignment = slot.getCourseAssignment();
        return new ScheduleSlotResponse(
                slot.getId(),
                assignment.getId(),
                assignment.getCourse().getId(),
                assignment.getCourse().getCode(),
                assignment.getCourse().getName(),
                assignment.getSection().getId(),
                assignment.getSection().getDisplayName(),
                assignment.getSection().getGrade().getId(),
                assignment.getSection().getGrade().getName(),
                assignment.getTeacher().getId(),
                assignment.getTeacher().getPerson().getFullName(),
                slot.getDayOfWeek(),
                dayLabel(slot.getDayOfWeek()),
                slot.getStartTime(),
                slot.getEndTime(),
                slot.getRoom() != null ? slot.getRoom() : assignment.getSection().getRoom(),
                slot.getFloor() != null ? slot.getFloor() : assignment.getSection().getFloor());
    }

    public List<ScheduleDayResponse> toWeek(List<ScheduleSlot> slots) {
        return week(slots.stream().map(this::toResponse).toList());
    }

    /** Agrupa por dia bloques ya convertidos (por ejemplo, los del horario en cache de un salon). */
    public List<ScheduleDayResponse> week(List<ScheduleSlotResponse> slots) {
        Map<DayOfWeek, List<ScheduleSlotResponse>> grouped = slots.stream()
                .collect(Collectors.groupingBy(ScheduleSlotResponse::dayOfWeek));

        List<ScheduleDayResponse> days = new ArrayList<>();
        for (DayOfWeek day : WEEK) {
            List<ScheduleSlotResponse> daySlots = grouped.getOrDefault(day, List.of()).stream()
                    .sorted((a, b) -> a.startTime().compareTo(b.startTime()))
                    .toList();
            days.add(new ScheduleDayResponse(day, dayLabel(day), daySlots));
        }
        return days;
    }

    public String dayLabel(DayOfWeek day) {
        String label = day.getDisplayName(TextStyle.FULL, LOCALE);
        return label.substring(0, 1).toUpperCase(LOCALE) + label.substring(1);
    }
}
