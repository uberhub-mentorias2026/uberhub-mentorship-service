package br.com.uberhub.mentorship.mapper;

import org.springframework.stereotype.Component;

import br.com.uberhub.mentorship.dto.response.MentorshipResponse;
import br.com.uberhub.mentorship.model.ChangeRequest;
import br.com.uberhub.mentorship.model.Feedback;
import br.com.uberhub.mentorship.model.Mentorship;
import br.com.uberhub.mentorship.model.Schedule;
import java.util.ArrayList;

@Component
public class MentorshipMapper {

    public MentorshipResponse toResponse(Mentorship mentorship) {
        Schedule schedule = mentorship.getSchedule();
        ChangeRequest changeRequest = mentorship.getChangeRequest();

        return new MentorshipResponse(
                mentorship.getId(),
                mentorship.getMentorId(),
                mentorship.getMenteeId(),
                mentorship.getTopic(),
                new ArrayList<>(mentorship.getTags()),
                mentorship.getStatus(),
                schedule != null ? schedule.getDateTime() : null,
                schedule != null ? schedule.getConfirmedByMentee() : null,
                toFeedbackResponse(mentorship.getMentorFeedback()),
                toFeedbackResponse(mentorship.getMenteeFeedback()),
                changeRequest != null ? changeRequest.getReason() : null,
                changeRequest != null ? changeRequest.getRequestedAt() : null,
                mentorship.getCreatedAt(),
                mentorship.getUpdatedAt()
        );
    }

    private MentorshipResponse.FeedbackResponse toFeedbackResponse(Feedback feedback) {
        if (feedback == null) {
            return null;
        }

        return new MentorshipResponse.FeedbackResponse(
                feedback.getRating(),
                feedback.getComment(),
                feedback.getCreatedAt()
        );
    }
}
