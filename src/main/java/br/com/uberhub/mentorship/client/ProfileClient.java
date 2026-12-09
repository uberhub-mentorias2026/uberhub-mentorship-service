package br.com.uberhub.mentorship.client;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import br.com.uberhub.mentorship.client.dto.ExternalModels.MentorProfileDto;
import br.com.uberhub.mentorship.exception.BusinessRuleException;

@Component
public class ProfileClient {

    private final RestClient restClient;

    public ProfileClient(@Value("${services.profile.url}") String profileUrl,
                         RestClient.Builder builder) {
        this.restClient = builder.baseUrl(profileUrl).build();
    }

    public List<MentorProfileDto> getApprovedMentors(String bearerToken) {
        try {
            MentorProfileDto[] body = restClient.get()
                    .uri("/api/v1/profiles/mentors?status=APPROVED")
                    .header(HttpHeaders.AUTHORIZATION, bearerToken)
                    .retrieve()
                    .body(MentorProfileDto[].class);
            return body == null ? Collections.emptyList() : Arrays.asList(body);
        } catch (Exception ex) {
            throw new BusinessRuleException(
                    "profile_service_unavailable",
                    "Não foi possível consultar mentores aprovados no profile-service");
        }
    }
}