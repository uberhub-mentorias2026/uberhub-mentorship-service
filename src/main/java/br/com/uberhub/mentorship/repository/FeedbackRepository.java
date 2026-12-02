package br.com.uberhub.mentorship.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.uberhub.mentorship.model.Feedback;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    List<Feedback> findByMentorshipId(Long mentorshipId);

    boolean existsByMentorshipIdAndType(Long mentorshipId, String type);
}
