package br.com.uberhub.mentorship.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MenteeFeedbackRequest(
        @NotNull @Min(1) @Max(5) Integer rating,
        @NotBlank(message = "Feedback textual é obrigatório") String feedback,
        @NotNull @Min(1) @Max(5) Integer mentorHelpfulness,
        @NotNull @Min(1) @Max(5) Integer goalAchievement) {
}
