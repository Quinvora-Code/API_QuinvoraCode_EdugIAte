package com.quinvoracode.iecmcr.security.jwt;

import com.quinvoracode.iecmcr.config.AppProperties;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.enums.UserStatus;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceImplTest {

    private static final String SECRET = "clave-de-pruebas-con-mas-de-treinta-y-dos-caracteres-1234567890";

    private JwtServiceImpl jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtServiceImpl(propertiesWith(SECRET, 60));
    }

    @Test
    @DisplayName("El token generado es valido y conserva el identificador del usuario")
    void generatesValidToken() {
        String token = jwtService.generateAccessToken(principal(42L));

        assertThat(jwtService.isValid(token)).isTrue();
        assertThat(jwtService.extractUserId(token)).isEqualTo(42L);
        assertThat(jwtService.accessTokenExpiresInSeconds()).isEqualTo(3600);
    }

    @Test
    @DisplayName("Un token firmado con otra clave es rechazado")
    void rejectsTokenSignedWithAnotherKey() {
        JwtServiceImpl other = new JwtServiceImpl(
                propertiesWith("otra-clave-distinta-de-al-menos-treinta-y-dos-caracteres", 60));
        String foreignToken = other.generateAccessToken(principal(42L));

        assertThat(jwtService.isValid(foreignToken)).isFalse();
    }

    @Test
    @DisplayName("Un token expirado es rechazado")
    void rejectsExpiredToken() {
        JwtServiceImpl expiring = new JwtServiceImpl(propertiesWith(SECRET, -10));
        String expired = expiring.generateAccessToken(principal(7L));

        assertThat(expiring.isValid(expired)).isFalse();
    }

    @Test
    @DisplayName("Una clave demasiado corta impide construir el servicio")
    void rejectsShortSecret() {
        assertThatThrownBy(() -> new JwtServiceImpl(propertiesWith("corta", 60)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32");
    }

    private AppUserDetails principal(Long id) {
        return AppUserDetails.builder()
                .id(id)
                .username("usuario" + id)
                .password("hash")
                .roleId(1L)
                .roleCode(RoleCode.DOCENTE)
                .personId(id)
                .fullName("Usuario De Prueba")
                .status(UserStatus.ACTIVE)
                .permissions(Map.of())
                .build();
    }

    private AppProperties propertiesWith(String secret, long accessTokenMinutes) {
        AppProperties.Jwt jwt = new AppProperties.Jwt("iecmcr-test", secret, accessTokenMinutes, 7, 0);
        return new AppProperties("America/Lima", null, null, null, jwt, null, null, null, null);
    }
}
