package br.com.uberhub.mentorship.client;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import br.com.uberhub.mentorship.client.dto.ExternalModels.MatchmakingRequest;
import br.com.uberhub.mentorship.client.dto.ExternalModels.MatchmakingResponse;
import br.com.uberhub.mentorship.client.dto.ExternalModels.MentorProfileDto;
import br.com.uberhub.mentorship.model.MentorshipPreferences;

@Component
@ConditionalOnProperty(name = "services.matchmaking.stub-enabled", havingValue = "false", matchIfMissing = true)
public class HttpMatchmakingClient implements MatchmakingClient {

    private static final Logger log = LoggerFactory.getLogger(HttpMatchmakingClient.class);
    private final RestClient restClient;

    public HttpMatchmakingClient(@Value("${services.matchmaking.url}") String matchmakingUrl,
                                 RestClient.Builder builder) {
        this.restClient = builder.baseUrl(matchmakingUrl).build();
    }

    @Override
    public Optional<MatchmakingResponse> findBestMentor(String menteeId,
                                                        MentorshipPreferences preferences,
                                                        List<MentorProfileDto> availableMentors,
                                                        String bearerToken) {
        try {
            MatchmakingResponse response = restClient.post()
                    .uri("/api/v1/matchmaking")
                    .header(HttpHeaders.AUTHORIZATION, bearerToken)
                    .body(new MatchmakingRequest(menteeId, preferences, availableMentors))
                    .retrieve()
                    .body(MatchmakingResponse.class);
            if (response == null || response.mentorId() == null || response.mentorId().isBlank()) {
                return Optional.empty();
            }
            return Optional.of(response);
        } catch (Exception ex) {
            log.warn("Falha ao consultar matchmaking-service; mentoria seguirá como pending_match: {}", ex.getMessage());
            return Optional.empty();
        }
    }
}