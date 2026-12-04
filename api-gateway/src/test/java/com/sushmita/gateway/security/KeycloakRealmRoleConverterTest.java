package com.sushmita.gateway.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class KeycloakRealmRoleConverterTest {
    @Test
    void mapsRealmRolesToSpringAuthorities() {
        Jwt jwt = new Jwt("token", Instant.now(), Instant.now().plusSeconds(60),
                Map.of("alg", "none"), Map.of("sub", "user-1", "realm_access", Map.of("roles", java.util.List.of("ADMIN"))));

        assertThat(new KeycloakRealmRoleConverter().convert(jwt))
                .extracting(org.springframework.security.core.GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
    }
}
