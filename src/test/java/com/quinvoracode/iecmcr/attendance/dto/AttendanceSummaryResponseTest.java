package com.quinvoracode.iecmcr.attendance.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AttendanceSummaryResponseTest {

    @Test
    @DisplayName("Las tardanzas y justificaciones cuentan como asistencia")
    void countsLateAndJustifiedAsAttendance() {
        AttendanceSummaryResponse summary = AttendanceSummaryResponse.of(15, 3, 2, 5);

        assertThat(summary.total()).isEqualTo(25);
        assertThat(summary.attendanceRate()).isEqualTo(92.0);
        assertThat(summary.absenceRate()).isEqualTo(8.0);
    }

    @Test
    @DisplayName("Sin registros los porcentajes son cero y no se divide por cero")
    void handlesEmptySummary() {
        AttendanceSummaryResponse summary = AttendanceSummaryResponse.of(0, 0, 0, 0);

        assertThat(summary.total()).isZero();
        assertThat(summary.attendanceRate()).isZero();
        assertThat(summary.absenceRate()).isZero();
    }

    @Test
    @DisplayName("Los porcentajes se redondean a dos decimales")
    void roundsToTwoDecimals() {
        AttendanceSummaryResponse summary = AttendanceSummaryResponse.of(1, 0, 2, 0);

        assertThat(summary.attendanceRate()).isEqualTo(33.33);
        assertThat(summary.absenceRate()).isEqualTo(66.67);
    }
}
