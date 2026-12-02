package br.com.uberhub.mentorship.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Converte o claim de roles do JWT em authorities do Spring, de forma tolerante:
 * - aceita vários nomes de claim separados por vírgula ("roles,role"): usa o primeiro presente no token;
 * - aceita texto ("mentor"), texto com vários valores ("ROLE_MENTEE,ROLE_MENTOR" ou "mentor admin") ou lista;
 * - ignora maiúsculas/minúsculas e aceita o prefixo ROLE_ já presente.
 * Resultado: "Admin", "ADMIN" e "ROLE_ADMIN" viram ROLE_ADMIN.
 */
public class JwtRolesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    private final List<String> claimNames;

    public JwtRolesConverter(String claimNames) {
        this.claimNames = Arrays.stream(claimNames.split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .toList();
    }

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        Object raw = null;
        for (String name : claimNames) {
            raw = jwt.getClaim(name);
            if (raw != null) {
                break;
            }
        }

        List<String> values = new ArrayList<>();
        if (raw instanceof Collection<?> items) {
            items.forEach(item -> values.add(String.valueOf(item)));
        } else if (raw instanceof String text) {
            values.addAll(Arrays.asList(text.split("[\\s,]+")));
        }

        List<GrantedAuthority> authorities = new ArrayList<>();
        for (String value : values) {
            String role = value.trim().toUpperCase(Locale.ROOT);
            if (role.isEmpty()) {
                continue;
            }
            authorities.add(new SimpleGrantedAuthority(role.startsWith("ROLE_") ? role : "ROLE_" + role));
        }
        return authorities;
    }
}
