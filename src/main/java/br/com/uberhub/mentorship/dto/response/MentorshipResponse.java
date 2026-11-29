package br.com.uberhub.mentorship.dto.response;

import java.time.Instant;
import java.util.List;

import br.com.uberhub.mentorship.model.MentorshipStatus;

public record MentorshipResponse(
        Long id,
        String mentorId,
        String menteeId,
        String topic,
        List<String> tags,
        MentorshipStatus status,
        Instant scheduleDateTime,
        Boolean scheduleConfirmedByMentee,
        FeedbackResponse mentorFeedback,
        FeedbackResponse menteeFeedback,
        String changeRequestReason,
        Instant changeRequestedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public record FeedbackResponse(
            Integer rating,
            String comment,
            Instant createdAt
    ) {
    }
}
