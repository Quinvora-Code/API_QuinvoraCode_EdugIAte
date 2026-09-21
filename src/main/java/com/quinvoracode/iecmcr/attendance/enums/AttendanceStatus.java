package com.quinvoracode.iecmcr.attendance.enums;

public enum AttendanceStatus {
    PRESENT,
    LATE,
    ABSENT,
    JUSTIFIED;

    public boolean countsAsAttended() {
        return this == PRESENT || this == LATE || this == JUSTIFIED;
    }
}
