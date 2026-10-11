package com.quinvoracode.iecmcr.dashboard.repository.projection;

public interface StudentSubmissionTotalsView {

    Number getTotal();

    Number getPending();

    Number getSubmitted();

    Number getMissing();

    Number getApproved();

    Number getFailed();
}
