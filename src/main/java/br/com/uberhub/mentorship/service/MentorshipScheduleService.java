package br.com.uberhub.mentorship.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.uberhub.mentorship.dto.request.ScheduleMentorshipRequest;
import br.com.uberhub.mentorship.dto.response.MentorshipScheduleResponse;
import br.com.uberhub.mentorship.exception.BusinessRuleException;
import br.com.uberhub.mentorship.exception.NotFoundException;
import br.com.uberhub.mentorship.mapper.MentorshipScheduleMapper;
import br.com.uberhub.mentorship.model.Mentorship;
import br.com.uberhub.mentorship.model.MentorshipStatus;
import br.com.uberhub.mentorship.model.ScheduledSession;
import br.com.uberhub.mentorship.repository.MentorshipRepository;

@Service
public class MentorshipScheduleService {

    private final MentorshipRepository repository;
    private final MentorshipScheduleMapper mapper;

    public MentorshipScheduleService(MentorshipRepository repository, MentorshipScheduleMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    /** Mentor registra ou reagenda a sessão (matched -> scheduled ou scheduled -> scheduled). */
    @Transactional
    public MentorshipScheduleResponse schedule(Long id, ScheduleMentorshipRequest request, String mentorId) {
        Mentorship mentorship = findForMentor(id, mentorId);

        if (!mentorship.getStatus().canTransitionTo(MentorshipStatus.SCHEDULED)) {
            throw new BusinessRuleException(
                    "invalid_status_transition",
                    "Não é possível agendar uma mentoria com status " + mentorship.getStatus().getValue());
        }

        ScheduledSession session = ScheduledSession.builder()
                .scheduledAt(request.scheduledAt())
                .duration(request.duration())
                .format(request.format())
                .meetingLink(request.meetingLink())
                .location(request.location())
                .timezone(request.timezone())
                .confirmationStatus("pending")
                .build();

        mentorship.setScheduledSession(session);
        mentorship.setStatus(MentorshipStatus.SCHEDULED);

        return mapper.toResponse(repository.save(mentorship));
    }

    /**
     * Mentorado confirma ou recusa o horário (README 5.4):
     * - confirmed = true  -> mantém scheduled, confirmationStatus = "confirmed"
     * - confirmed = false -> volta a matched, confirmationStatus = "rejected"
     */
    @Transactional
    public MentorshipScheduleResponse confirmSchedule(Long id, boolean confirmed, String menteeId) {
        Mentorship mentorship = findForMentee(id, menteeId);

        if (mentorship.getStatus() != MentorshipStatus.SCHEDULED || mentorship.getScheduledSession() == null) {
            throw new BusinessRuleException(
                    "no_scheduled_session",
                    "Não há sessão agendada aguardando confirmação");
        }

        if (confirmed) {
            mentorship.getScheduledSession().setConfirmationStatus("confirmed");
            mentorship.setStatus(MentorshipStatus.SCHEDULED);
        } else {
            mentorship.getScheduledSession().setConfirmationStatus("rejected");
            mentorship.setStatus(MentorshipStatus.MATCHED);
        }

        return mapper.toResponse(repository.save(mentorship));
    }

    /**
     * Participante cancela a mentoria (README 5.4: só aceita {"status":"cancelled"}).
     */
    @Transactional
    public MentorshipScheduleResponse updateStatus(Long id, MentorshipStatus newStatus, String userId) {
        Mentorship mentorship = findForParticipant(id, userId);

        if (newStatus != MentorshipStatus.CANCELLED) {
            throw new BusinessRuleException(
                    "invalid_status_transition",
                    "PUT /status aceita apenas o status 'cancelled'");
        }

        if (!mentorship.getStatus().canTransitionTo(MentorshipStatus.CANCELLED)) {
            throw new BusinessRuleException(
                    "invalid_status_transition",
                    "Não é possível cancelar uma mentoria com status " + mentorship.getStatus().getValue());
        }

        mentorship.setStatus(MentorshipStatus.CANCELLED);
        return mapper.toResponse(repository.save(mentorship));
    }

    private Mentorship findForMentor(Long id, String mentorId) {
        Mentorship mentorship = findById(id);
        if (mentorship.getMentorId() == null || !mentorship.getMentorId().equals(mentorId)) {
            throw new NotFoundException("Mentoria não encontrada");
        }
        return mentorship;
    }

    private Mentorship findForMentee(Long id, String menteeId) {
        Mentorship mentorship = findById(id);
        if (!mentorship.getMenteeId().equals(menteeId)) {
            throw new NotFoundException("Mentoria não encontrada");
        }
        return mentorship;
    }

    private Mentorship findForParticipant(Long id, String userId) {
        Mentorship mentorship = findById(id);
        boolean isMentor = userId.equals(mentorship.getMentorId());
        boolean isMentee = userId.equals(mentorship.getMenteeId());
        if (!isMentor && !isMentee) {
            throw new NotFoundException("Mentoria não encontrada");
        }
        return mentorship;
    }

    private Mentorship findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Mentoria não encontrada"));
    }
}
