package com.quinvoracode.iecmcr.dashboard.repository.projection;

public interface AssignmentProgressView {

    String getLabel();

    String getCourse();

    Number getSubmitted();

    Number getGraded();

    Number getPending();
}
