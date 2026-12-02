package br.com.uberhub.mentorship.dto.response;

import java.time.Instant;

import br.com.uberhub.mentorship.model.MentorshipStatus;
import br.com.uberhub.mentorship.model.ScheduledSession;

public record MentorshipScheduleResponse(
        Long id,
        String mentorId,
        String menteeId,
        MentorshipStatus status,
        ScheduledSession scheduledSession,
        Instant updatedAt) {
}
