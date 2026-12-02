package br.com.uberhub.mentorship.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.uberhub.mentorship.model.ChangeRequest;

public interface ChangeRequestRepository extends JpaRepository<ChangeRequest, Long> {

    List<ChangeRequest> findByMentorshipIdOrderByCreatedAtDesc(Long mentorshipId);
}
