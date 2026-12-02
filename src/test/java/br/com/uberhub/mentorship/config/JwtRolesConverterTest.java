package br.com.uberhub.mentorship.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class JwtRolesConverterTest {

    private Jwt jwtWith(String claimName, Object value) {
        Jwt.Builder builder = Jwt.withTokenValue("token").header("alg", "HS256").subject("user-1");
        if (value != null) {
            builder.claim(claimName, value);
        }
        return builder.build();
    }

    @Test
    void textoEmMinusculo_viraRoleEmMaiusculo() {
        var result = new JwtRolesConverter("role").convert(jwtWith("role", "mentee"));
        assertThat(result).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_MENTEE");
    }

    @Test
    void formatoDoAuthService_textoSeparadoPorVirgulaComPrefixoRole() {
        var result = new JwtRolesConverter("roles").convert(jwtWith("roles", "ROLE_MENTEE,ROLE_MENTOR"));
        assertThat(result).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_MENTEE", "ROLE_MENTOR");
    }

    @Test
    void listaComCapitalizacaoMista_ePrefixoRoleJaPresente() {
        var result = new JwtRolesConverter("role").convert(jwtWith("role", List.of("Admin", "ROLE_MENTOR")));
        assertThat(result).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_MENTOR");
    }

    @Test
    void textoComVariosValores_separadosPorEspaco() {
        var result = new JwtRolesConverter("role").convert(jwtWith("role", "mentor admin"));
        assertThat(result).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_MENTOR", "ROLE_ADMIN");
    }

    @Test
    void variosNomesDeClaim_usaOPrimeiroQueExistir() {
        var converter = new JwtRolesConverter("roles,role");
        var soComRole = converter.convert(jwtWith("role", "mentee"));
        assertThat(soComRole).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_MENTEE");

        Jwt ambos = Jwt.withTokenValue("token").header("alg", "HS256").subject("u")
                .claim("roles", "ROLE_ADMIN").claim("role", "mentee").build();
        assertThat(converter.convert(ambos)).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_ADMIN");
    }

    @Test
    void semClaimDeRole_retornaVazio() {
        var result = new JwtRolesConverter("roles,role").convert(jwtWith("role", null));
        assertThat(result).isEmpty();
    }
}
