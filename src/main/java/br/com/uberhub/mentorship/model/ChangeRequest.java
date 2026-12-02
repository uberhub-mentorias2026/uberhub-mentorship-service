package br.com.uberhub.mentorship.model;

import java.time.Instant;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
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
@Table(name = "change_requests")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChangeRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mentorship_id", nullable = false)
    private Long mentorshipId;

    @Column(name = "mentee_id", nullable = false, length = 64)
    private String menteeId;

    @Column(name = "previous_mentor_id", length = 64)
    private String previousMentorId;

    @Column(name = "change_type", nullable = false, length = 64)
    private String changeType;

    @Column(nullable = false, length = 2000)
    private String reason;

    /** pending, approved, rejected */
    @Column(nullable = false, length = 32)
    @Builder.Default
    private String status = "pending";

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;
}
