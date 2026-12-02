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
@Table(name = "feedbacks")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mentorship_id", nullable = false)
    private Long mentorshipId;

    @Column(name = "author_id", nullable = false, length = 64)
    private String authorId;

    /** "mentor" ou "mentee" */
    @Column(nullable = false, length = 16)
    private String type;

    /** Feedback do mentor */
    @Column(name = "session_completed")
    private Boolean sessionCompleted;

    /** Avaliação do mentorado */
    private Integer rating;

    @Column(length = 2000)
    private String feedback;

    @Column(name = "mentor_helpfulness")
    private Integer mentorHelpfulness;

    @Column(name = "goal_achievement")
    private Integer goalAchievement;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;
}
