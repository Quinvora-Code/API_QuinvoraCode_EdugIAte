package com.quinvoracode.iecmcr.identity.enums;

public enum RoleCode {
    DIRECTOR,
    SECRETARIA,
    DOCENTE,
    ESTUDIANTE;

    public boolean isAdministrative() {
        return this == DIRECTOR || this == SECRETARIA;
    }

    public String authority() {
        return "ROLE_" + name();
    }
}
