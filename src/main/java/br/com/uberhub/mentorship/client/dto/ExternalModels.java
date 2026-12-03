package br.com.uberhub.mentorship.client.dto;

import java.util.List;

import br.com.uberhub.mentorship.model.MentorshipPreferences;

public final class ExternalModels {

    private ExternalModels() {
    }

    public record MentorProfileDto(
            String mentorId,
            String miniBio,
            List<String> areas,
            String schedulingLink,
            String status) {
    }

    public record ExternalVoucherDto(
            String id,
            String code,
            String menteeId,
            Integer value,
            String status,
            Boolean mentorshipEligible,
            String expiresAt) {
    }

    public record CreateRewardVoucherRequest(
            String menteeId,
            int value,
            boolean mentorshipEligible,
            String expiresAt) {
    }

    public record MatchmakingRequest(
            String menteeId,
            MentorshipPreferences preferences,
            List<MentorProfileDto> availableMentors) {
    }

    public record MatchmakingResponse(
            String mentorId,
            Double matchScore,
            String confidence) {
    }
}
