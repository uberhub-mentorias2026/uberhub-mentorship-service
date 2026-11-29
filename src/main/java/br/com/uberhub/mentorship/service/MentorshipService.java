package br.com.uberhub.mentorship.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.uberhub.mentorship.client.MatchmakingClient;
import br.com.uberhub.mentorship.dto.request.CreateMentorshipRequest;
import br.com.uberhub.mentorship.dto.response.MentorshipResponse;
import br.com.uberhub.mentorship.mapper.MentorshipMapper;
import br.com.uberhub.mentorship.model.Mentorship;
import br.com.uberhub.mentorship.model.MentorshipStatus;
import br.com.uberhub.mentorship.repository.MentorshipRepository;

@Service
public class MentorshipService {

    private final MentorshipRepository repository;
    private final MatchmakingClient matchmakingClient;
    private final MentorshipMapper mapper;

    public MentorshipService(
            MentorshipRepository repository,
            MatchmakingClient matchmakingClient,
            MentorshipMapper mapper) {
        this.repository = repository;
        this.matchmakingClient = matchmakingClient;
        this.mapper = mapper;
    }

    @Transactional
    public MentorshipResponse create(String menteeId, CreateMentorshipRequest request) {
        String mentorId = matchmakingClient.findMentorId(request.tags());

        Mentorship mentorship = Mentorship.builder()
                .mentorId(mentorId)
                .menteeId(menteeId)
                .topic(request.topic())
                .tags(request.tags())
                .status(MentorshipStatus.PENDING)
                .build();

        Mentorship savedMentorship = repository.save(mentorship);

        return mapper.toResponse(savedMentorship);
    }

    @Transactional(readOnly = true)
    public List<MentorshipResponse> listByMentee(String menteeId) {
        return repository.findByMenteeId(menteeId)
                .stream()
                .map(mapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MentorshipResponse> listByMentor(String mentorId) {
        return repository.findByMentorId(mentorId)
                .stream()
                .map(mapper::toResponse)
                .collect(Collectors.toList());
    }
}