package br.com.uberhub.mentorship.security;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Id do usuário autenticado. No JWT do auth-service, o claim "sub" é o e-mail e o id fica em "userId".
 * Se "userId" não existir (tokens de teste), usa o "sub".
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static String id(Jwt jwt) {
        String userId = jwt.getClaimAsString("userId");
        return (userId != null && !userId.isBlank()) ? userId : jwt.getSubject();
    }
}
