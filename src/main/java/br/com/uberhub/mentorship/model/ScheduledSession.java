package br.com.uberhub.mentorship.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Embeddable
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduledSession {

    @Column(name = "scheduled_at")
    private Instant scheduledAt;

    @Column(name = "session_duration")
    private Integer duration;

    @Column(name = "session_format", length = 32)
    private String format;

    @Column(name = "meeting_link", length = 500)
    private String meetingLink;

    @Column(name = "session_location", length = 255)
    private String location;

    @Column(name = "session_timezone", length = 64)
    private String timezone;

    @Column(name = "confirmation_status", length = 32)
    private String confirmationStatus;
}
