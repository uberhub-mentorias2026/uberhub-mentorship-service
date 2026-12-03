package br.com.uberhub.mentorship.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ChangeRequestDto(
        @NotBlank(message = "changeType é obrigatório") String changeType,
        @NotBlank(message = "reason é obrigatório") String reason) {
}
