package br.com.uberhub.mentorship.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.uberhub.mentorship.client.AdminClient;
import br.com.uberhub.mentorship.client.MatchmakingClient;
import br.com.uberhub.mentorship.client.ProfileClient;
import br.com.uberhub.mentorship.client.dto.ExternalModels.ExternalVoucherDto;
import br.com.uberhub.mentorship.client.dto.ExternalModels.MatchmakingResponse;
import br.com.uberhub.mentorship.client.dto.ExternalModels.MentorProfileDto;
import br.com.uberhub.mentorship.dto.request.ChangeRequestDto;
import br.com.uberhub.mentorship.dto.request.CreateMentorshipRequest;
import br.com.uberhub.mentorship.dto.request.MenteeFeedbackRequest;
import br.com.uberhub.mentorship.dto.request.MentorFeedbackRequest;
import br.com.uberhub.mentorship.dto.response.MentorshipResponse;
import br.com.uberhub.mentorship.exception.BusinessRuleException;
import br.com.uberhub.mentorship.exception.NotFoundException;
import br.com.uberhub.mentorship.model.ChangeRequest;
import br.com.uberhub.mentorship.model.Feedback;
import br.com.uberhub.mentorship.model.Mentorship;
import br.com.uberhub.mentorship.model.MentorshipPreferences;
import br.com.uberhub.mentorship.model.MentorshipStatus;
import br.com.uberhub.mentorship.repository.ChangeRequestRepository;
import br.com.uberhub.mentorship.repository.FeedbackRepository;
import br.com.uberhub.mentorship.repository.MentorshipRepository;

@Service
public class MentorshipService {

    private static final Logger log = LoggerFactory.getLogger(MentorshipService.class);

    private final MentorshipRepository repository;
    private final FeedbackRepository feedbackRepository;
    private final ChangeRequestRepository changeRequestRepository;
    private final AdminClient adminClient;
    private final ProfileClient profileClient;
    private final MatchmakingClient matchmakingClient;

    public MentorshipService(MentorshipRepository repository,
                             FeedbackRepository feedbackRepository,
                             ChangeRequestRepository changeRequestRepository,
                             AdminClient adminClient,
                             ProfileClient profileClient,
                             MatchmakingClient matchmakingClient) {
        this.repository = repository;
        this.feedbackRepository = feedbackRepository;
        this.changeRequestRepository = changeRequestRepository;
        this.adminClient = adminClient;
        this.profileClient = profileClient;
        this.matchmakingClient = matchmakingClient;
    }

    @Transactional
    public MentorshipResponse create(String menteeId, CreateMentorshipRequest request, String bearerToken) {
        String voucherId = resolveVoucherId(request.voucherId(), bearerToken);
        adminClient.consumeVoucher(voucherId, bearerToken);

        CreateMentorshipRequest.PreferencesRequest prefReq = request.preferences();
        MentorshipPreferences preferences = MentorshipPreferences.builder()
                .expertise(prefReq.expertise() == null ? new ArrayList<>() : new ArrayList<>(prefReq.expertise()))
                .availableTimes(prefReq.availableTimes() == null ? new ArrayList<>() : new ArrayList<>(prefReq.availableTimes()))
                .preferredLanguage(prefReq.preferredLanguage())
                .sessionFormat(prefReq.sessionFormat())
                .build();

        Mentorship mentorship = repository.save(Mentorship.builder()
                .menteeId(menteeId)
                .voucherId(voucherId)
                .status(MentorshipStatus.PENDING_MATCH)
                .preferences(preferences)
                .build());

        List<MentorProfileDto> candidates = fetchApprovedCandidates(menteeId, bearerToken);

        if (!candidates.isEmpty()) {
            Optional<MatchmakingResponse> match = matchmakingClient
                    .findBestMentor(menteeId, preferences, candidates, bearerToken);
            if (match.isPresent()) {
                mentorship.setMentorId(match.get().mentorId());
                mentorship.setMatchingScore(match.get().matchScore());
                transition(mentorship, MentorshipStatus.MATCHED);
                mentorship = repository.save(mentorship);
            }
        }
        return MentorshipResponse.from(mentorship);
    }

    private List<MentorProfileDto> fetchApprovedCandidates(String menteeId, String bearerToken) {
        try {
            return profileClient.getApprovedMentors(bearerToken).stream()
                    .filter(m -> m.mentorId() != null && !m.mentorId().equals(menteeId))
                    .toList();
        } catch (Exception ex) {
            log.warn("Falha ao consultar profile-service; mentoria seguirá como pending_match: {}", ex.getMessage());
            return Collections.emptyList();
        }
    }

    private String resolveVoucherId(String requestedVoucherId, String bearerToken) {
        if (requestedVoucherId != null && !requestedVoucherId.isBlank()) {
            return requestedVoucherId.trim();
        }
        return adminClient.getMyVouchers(bearerToken).stream()
                .filter(v -> "redeemed".equalsIgnoreCase(v.status()))
                .filter(v -> v.mentorshipEligible() == null || v.mentorshipEligible())
                .map(ExternalVoucherDto::id)
                .findFirst()
                .orElseThrow(() -> new BusinessRuleException(
                        "voucher_required",
                        "Nenhum voucher resgatado elegível encontrado para solicitar mentoria"));
    }

    @Transactional(readOnly = true)
    public List<MentorshipResponse> listByMentee(String menteeId) {
        return repository.findByMenteeIdOrderByCreatedAtDesc(menteeId).stream()
                .map(MentorshipResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MentorshipResponse> listByMentor(String mentorId) {
        return repository.findByMentorIdOrderByCreatedAtDesc(mentorId).stream()
                .map(MentorshipResponse::from)
                .toList();
    }

    @Transactional
    public MentorshipResponse submitMentorFeedback(Long mentorshipId, String mentorId, MentorFeedbackRequest request) {
        Mentorship mentorship = repository.findById(mentorshipId)
                .filter(m -> mentorId.equals(m.getMentorId()))
                .orElseThrow(() -> new NotFoundException("Mentoria não encontrada para este mentor"));

        if (Boolean.TRUE.equals(request.sessionCompleted())) {
            transition(mentorship, MentorshipStatus.IN_PROGRESS);
        }

        feedbackRepository.save(Feedback.builder()
                .mentorshipId(mentorship.getId())
                .authorId(mentorId)
                .type("mentor")
                .sessionCompleted(request.sessionCompleted())
                .build());

        return MentorshipResponse.from(repository.save(mentorship));
    }

    @Transactional
    public MentorshipResponse submitMenteeFeedback(Long mentorshipId, String menteeId, MenteeFeedbackRequest request) {
        Mentorship mentorship = repository.findById(mentorshipId)
                .filter(m -> menteeId.equals(m.getMenteeId()))
                .orElseThrow(() -> new NotFoundException("Mentoria não encontrada para este mentorado"));

        if (mentorship.isMenteeFeedbackSubmitted()
                || feedbackRepository.existsByMentorshipIdAndType(mentorship.getId(), "mentee")) {
            throw new BusinessRuleException("feedback_already_submitted", "Avaliação do mentorado já foi enviada");
        }
        if (mentorship.getStatus() != MentorshipStatus.IN_PROGRESS) {
            throw new BusinessRuleException("mentorship_not_in_progress",
                    "A mentoria precisa estar em andamento (in_progress) para receber avaliação");
        }

        transition(mentorship, MentorshipStatus.COMPLETED);
        mentorship.setMenteeFeedbackSubmitted(true);

        feedbackRepository.save(Feedback.builder()
                .mentorshipId(mentorship.getId())
                .authorId(menteeId)
                .type("mentee")
                .rating(request.rating())
                .feedback(request.feedback())
                .mentorHelpfulness(request.mentorHelpfulness())
                .goalAchievement(request.goalAchievement())
                .build());

        Mentorship saved = repository.save(mentorship);

        if (request.rating() != null && request.rating() >= 4
                && request.goalAchievement() != null && request.goalAchievement() >= 4) {
            try {
                adminClient.createRewardVoucher(menteeId);
            } catch (Exception ex) {
                log.warn("Falha ao emitir voucher de recompensa para mentee {}: {}", menteeId, ex.getMessage());
            }
        }
        return MentorshipResponse.from(saved);
    }

    @Transactional
    public MentorshipResponse requestChange(Long mentorshipId, String menteeId, ChangeRequestDto request) {
        Mentorship mentorship = repository.findById(mentorshipId)
                .filter(m -> menteeId.equals(m.getMenteeId()))
                .orElseThrow(() -> new NotFoundException("Mentoria não encontrada para este mentorado"));

        String previousMentorId = mentorship.getMentorId();
        transition(mentorship, MentorshipStatus.CHANGE_REQUESTED);

        changeRequestRepository.save(ChangeRequest.builder()
                .mentorshipId(mentorship.getId())
                .menteeId(menteeId)
                .previousMentorId(previousMentorId)
                .changeType(request.changeType())
                .reason(request.reason())
                .build());

        return MentorshipResponse.from(repository.save(mentorship));
    }

    private void transition(Mentorship mentorship, MentorshipStatus target) {
        MentorshipStatus current = mentorship.getStatus();
        if (current == null || !current.canTransitionTo(target)) {
            throw new BusinessRuleException(
                    "invalid_status_transition",
                    "Transição de status inválida de " + (current == null ? "null" : current.getValue())
                            + " para " + target.getValue());
        }
        mentorship.setStatus(target);
    }
}