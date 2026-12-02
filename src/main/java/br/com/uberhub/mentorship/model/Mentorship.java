package br.com.uberhub.mentorship.model;

import java.time.Instant;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "mentorships")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mentorship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mentee_id", nullable = false, length = 64)
    private String menteeId;

    /** Pode ser nulo enquanto status = pending_match. */
    @Column(name = "mentor_id", length = 64)
    private String mentorId;

    @Column(name = "voucher_id", length = 64)
    private String voucherId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MentorshipStatus status;

    @Column(name = "matching_score")
    private Double matchingScore;

    @Column(name = "mentee_feedback_submitted", nullable = false)
    @Builder.Default
    private boolean menteeFeedbackSubmitted = false;

    @Embedded
    private MentorshipPreferences preferences;

    @Embedded
    private ScheduledSession scheduledSession;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;
}
