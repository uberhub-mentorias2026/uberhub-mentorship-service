package br.com.uberhub.mentorship.client;

import java.util.List;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import br.com.uberhub.mentorship.client.dto.ExternalModels.MatchmakingResponse;
import br.com.uberhub.mentorship.client.dto.ExternalModels.MentorProfileDto;
import br.com.uberhub.mentorship.model.MentorshipPreferences;

@Component
@ConditionalOnProperty(name = "services.matchmaking.stub-enabled", havingValue = "true")
public class StubMatchmakingClient implements MatchmakingClient {

    @Override
    public Optional<MatchmakingResponse> findBestMentor(String menteeId,
                                                        MentorshipPreferences preferences,
                                                        List<MentorProfileDto> availableMentors,
                                                        String bearerToken) {
        return Optional.of(new MatchmakingResponse("mentor-stub-001", 0.85, "high"));
    }
}
