package com.quinvoracode.iecmcr.attendance.service;

import com.quinvoracode.iecmcr.attendance.dto.AttendanceSettingsRequest;
import com.quinvoracode.iecmcr.attendance.dto.AttendanceSettingsResponse;
import com.quinvoracode.iecmcr.attendance.entity.AttendanceSettings;

public interface AttendanceSettingsService {

    AttendanceSettingsResponse get(Long academicYearId);

    AttendanceSettingsResponse getForActiveYear();

    AttendanceSettingsResponse update(Long academicYearId, AttendanceSettingsRequest request);

    AttendanceSettings resolve(Long academicYearId);
}
