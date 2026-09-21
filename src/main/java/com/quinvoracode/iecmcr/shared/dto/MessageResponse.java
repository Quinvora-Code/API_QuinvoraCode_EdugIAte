package com.quinvoracode.iecmcr.shared.dto;

public record MessageResponse(String message) {

    public static MessageResponse of(String message) {
        return new MessageResponse(message);
    }
}
