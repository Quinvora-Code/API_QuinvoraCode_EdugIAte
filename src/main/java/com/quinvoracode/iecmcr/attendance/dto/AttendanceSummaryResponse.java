package com.quinvoracode.iecmcr.attendance.dto;

public record AttendanceSummaryResponse(
        long total,
        long present,
        long late,
        long absent,
        long justified,
        double attendanceRate,
        double absenceRate
) {

    public static AttendanceSummaryResponse of(long present, long late, long absent, long justified) {
        long total = present + late + absent + justified;
        long attended = present + late + justified;
        double attendanceRate = total == 0 ? 0 : Math.round((attended * 10000.0) / total) / 100.0;
        double absenceRate = total == 0 ? 0 : Math.round((absent * 10000.0) / total) / 100.0;
        return new AttendanceSummaryResponse(total, present, late, absent, justified, attendanceRate, absenceRate);
    }
}
