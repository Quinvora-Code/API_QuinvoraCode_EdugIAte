package com.quinvoracode.iecmcr.assignment.enums;

public enum QuestionType {
    SINGLE_CHOICE,
    MULTIPLE_CHOICE,
    TRUE_FALSE,
    OPEN_TEXT;

    public boolean isAutoGradable() {
        return this != OPEN_TEXT;
    }
}
