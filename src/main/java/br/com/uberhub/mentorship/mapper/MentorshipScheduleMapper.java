package br.com.uberhub.mentorship.mapper;

import org.springframework.stereotype.Component;

import br.com.uberhub.mentorship.dto.response.MentorshipScheduleResponse;
import br.com.uberhub.mentorship.model.Mentorship;

@Component
public class MentorshipScheduleMapper {

    public MentorshipScheduleResponse toResponse(Mentorship mentorship) {
        return new MentorshipScheduleResponse(
                mentorship.getId(),
                mentorship.getMentorId(),
                mentorship.getMenteeId(),
                mentorship.getStatus(),
                mentorship.getScheduledSession(),
                mentorship.getUpdatedAt());
    }
}
