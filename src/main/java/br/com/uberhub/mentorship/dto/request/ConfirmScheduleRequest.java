package br.com.uberhub.mentorship.dto.request;

import jakarta.validation.constraints.NotNull;

public record ConfirmScheduleRequest(
        @NotNull(message = "é obrigatório")
        Boolean confirmed) {
}
