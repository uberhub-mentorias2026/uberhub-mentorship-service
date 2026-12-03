package br.com.uberhub.mentorship.dto.request;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record CreateMentorshipRequest(
        String voucherId,
        @NotNull(message = "Preferências são obrigatórias") @Valid PreferencesRequest preferences) {

    public record PreferencesRequest(
            List<String> expertise,
            List<String> availableTimes,
            String preferredLanguage,
            String sessionFormat) {
    }
}
