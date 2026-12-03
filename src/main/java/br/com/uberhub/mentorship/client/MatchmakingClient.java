package br.com.uberhub.mentorship.client;

import java.util.List;
import java.util.Optional;

import br.com.uberhub.mentorship.client.dto.ExternalModels.MatchmakingResponse;
import br.com.uberhub.mentorship.client.dto.ExternalModels.MentorProfileDto;
import br.com.uberhub.mentorship.model.MentorshipPreferences;

public interface MatchmakingClient {

    Optional<MatchmakingResponse> findBestMentor(String menteeId,
                                                 MentorshipPreferences preferences,
                                                 List<MentorProfileDto> availableMentors,
                                                 String bearerToken);
}
