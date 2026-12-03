package br.com.uberhub.mentorship.dto.request;

import jakarta.validation.constraints.NotNull;

public record MentorFeedbackRequest(
        @NotNull(message = "sessionCompleted é obrigatório") Boolean sessionCompleted) {
}
