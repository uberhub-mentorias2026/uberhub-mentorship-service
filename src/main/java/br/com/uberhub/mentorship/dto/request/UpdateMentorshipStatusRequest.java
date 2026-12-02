package br.com.uberhub.mentorship.dto.request;

import br.com.uberhub.mentorship.model.MentorshipStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateMentorshipStatusRequest(
        @NotNull(message = "é obrigatório")
        MentorshipStatus status) {
}
