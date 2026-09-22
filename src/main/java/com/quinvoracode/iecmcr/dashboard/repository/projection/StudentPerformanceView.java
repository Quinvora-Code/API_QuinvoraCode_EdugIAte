package com.quinvoracode.iecmcr.dashboard.repository.projection;

public interface StudentPerformanceView {

    Long getStudentId();

    String getCode();

    String getName();

    String getSection();

    Number getPresent();

    Number getLate();

    Number getAbsent();

    Number getJustified();

    Number getTotal();

    Number getAverage();

    Number getGraded();

    Number getDelivered();

    Number getAssigned();
}
