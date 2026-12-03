package br.com.uberhub.mentorship.dto.response;

import java.time.Instant;

import br.com.uberhub.mentorship.model.Mentorship;
import br.com.uberhub.mentorship.model.MentorshipPreferences;
import br.com.uberhub.mentorship.model.MentorshipStatus;
import br.com.uberhub.mentorship.model.ScheduledSession;

public record MentorshipResponse(
        Long id,
        String menteeId,
        String mentorId,
        String voucherId,
        MentorshipStatus status,
        Double matchingScore,
        boolean menteeFeedbackSubmitted,
        MentorshipPreferences preferences,
        ScheduledSession scheduledSession,
        Instant createdAt,
        Instant updatedAt) {

    public static MentorshipResponse from(Mentorship m) {
        return new MentorshipResponse(
                m.getId(),
                m.getMenteeId(),
                m.getMentorId(),
                m.getVoucherId(),
                m.getStatus(),
                m.getMatchingScore(),
                m.isMenteeFeedbackSubmitted(),
                m.getPreferences(),
                m.getScheduledSession(),
                m.getCreatedAt(),
                m.getUpdatedAt());
    }
}
