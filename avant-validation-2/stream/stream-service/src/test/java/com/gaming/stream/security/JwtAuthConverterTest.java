package com.gaming.stream.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthConverterTest {

    private List<String> authorities(String... roles) {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none").subject("s")
                .claim("realm_access", Map.of("roles", List.of(roles))).build();
        return new JwtAuthConverter().convert(jwt).getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).toList();
    }

    @Test
    void organizerOfTheSharedRealmIsAnOrganization() {
        assertThat(authorities("ORGANIZER")).containsExactlyInAnyOrder("ROLE_ORGANIZER", "ROLE_ORGANIZATION");
    }

    @Test
    void otherRolesAreUnchanged() {
        assertThat(authorities("PLAYER", "ORGANIZATION")).containsExactly("ROLE_PLAYER", "ROLE_ORGANIZATION");
        assertThat(authorities("offline_access")).containsExactly("ROLE_offline_access");
    }
}
