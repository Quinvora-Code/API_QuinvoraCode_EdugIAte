package com.quinvoracode.iecmcr.academic.dto;

import com.quinvoracode.iecmcr.academic.enums.Shift;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SectionRequest(
        @NotNull(message = "El anio academico es obligatorio")
        Long academicYearId,

        @NotNull(message = "El grado es obligatorio")
        Long gradeId,

        @NotBlank(message = "El nombre de la seccion es obligatorio")
        @Pattern(regexp = "^[A-Z0-9]{1,10}$", message = "La seccion debe ser una letra o codigo corto en mayusculas")
        String name,

        @NotNull(message = "La capacidad es obligatoria")
        @Min(value = 1, message = "La capacidad minima es 1")
        @Max(value = 60, message = "La capacidad maxima es 60")
        Integer capacity,

        @Size(max = 40)
        String room,

        @Size(max = 30)
        String floor,

        @NotNull(message = "El turno es obligatorio")
        Shift shift,

        Long tutorTeacherId
) {
}
