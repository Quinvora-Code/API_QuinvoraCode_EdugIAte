package com.quinvoracode.iecmcr.schedule.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record ScheduleSlotRequest(
        @NotNull(message = "La asignacion de curso es obligatoria")
        Long courseAssignmentId,

        @NotNull(message = "El dia es obligatorio")
        DayOfWeek dayOfWeek,

        @NotNull(message = "La hora de inicio es obligatoria")
        @JsonFormat(pattern = "HH:mm")
        LocalTime startTime,

        @NotNull(message = "La hora de fin es obligatoria")
        @JsonFormat(pattern = "HH:mm")
        LocalTime endTime,

        @Size(max = 40)
        String room,

        @Size(max = 30)
        String floor
) {
}
