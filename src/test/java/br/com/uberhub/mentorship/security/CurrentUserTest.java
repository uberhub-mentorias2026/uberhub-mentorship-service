package br.com.uberhub.mentorship.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class CurrentUserTest {

    private Jwt.Builder base() {
        return Jwt.withTokenValue("token").header("alg", "HS256").subject("maria@exemplo.com");
    }

    @Test
    void usaOClaimUserId_quandoPresente() {
        Jwt jwt = base().claim("userId", "abc123").build();
        assertThat(CurrentUser.id(jwt)).isEqualTo("abc123");
    }

    @Test
    void usaOSub_quandoNaoHaUserId() {
        assertThat(CurrentUser.id(base().build())).isEqualTo("maria@exemplo.com");
    }

    @Test
    void usaOSub_quandoUserIdEstaEmBranco() {
        Jwt jwt = base().claim("userId", "  ").build();
        assertThat(CurrentUser.id(jwt)).isEqualTo("maria@exemplo.com");
    }
}
