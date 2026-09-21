package com.quinvoracode.iecmcr.schedule.service;

import com.quinvoracode.iecmcr.schedule.dto.ScheduleSlotRequest;
import com.quinvoracode.iecmcr.schedule.dto.ScheduleSlotResponse;
import com.quinvoracode.iecmcr.schedule.dto.WeeklyScheduleResponse;
import com.quinvoracode.iecmcr.schedule.entity.ScheduleSlot;

import java.time.DayOfWeek;
import java.util.List;

public interface ScheduleService {

    WeeklyScheduleResponse bySection(Long sectionId);

    WeeklyScheduleResponse byTeacher(Long teacherId, Long academicYearId);

    WeeklyScheduleResponse forCurrentTeacher();

    WeeklyScheduleResponse forCurrentStudent();

    List<ScheduleSlotResponse> teacherDay(Long teacherId, DayOfWeek day);

    List<ScheduleSlot> teacherSlotsForDay(Long teacherId, DayOfWeek day);

    ScheduleSlotResponse create(ScheduleSlotRequest request);

    ScheduleSlotResponse update(Long slotId, ScheduleSlotRequest request);

    void delete(Long slotId);
}
