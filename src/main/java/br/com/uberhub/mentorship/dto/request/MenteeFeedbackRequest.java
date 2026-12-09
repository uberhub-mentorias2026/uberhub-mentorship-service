package br.com.uberhub.mentorship.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record MenteeFeedbackRequest(
        @NotNull(message = "rating é obrigatório") @Min(1) @Max(5) Integer rating,
        String feedback,
        @Min(1) @Max(5) Integer mentorHelpfulness,
        @Min(1) @Max(5) Integer goalAchievement) {
}