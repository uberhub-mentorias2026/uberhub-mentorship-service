package br.com.uberhub.mentorship.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.uberhub.mentorship.dto.request.ScheduleMentorshipRequest;
import br.com.uberhub.mentorship.dto.response.MentorshipScheduleResponse;
import br.com.uberhub.mentorship.exception.BusinessRuleException;
import br.com.uberhub.mentorship.exception.NotFoundException;
import br.com.uberhub.mentorship.mapper.MentorshipScheduleMapper;
import br.com.uberhub.mentorship.model.Mentorship;
import br.com.uberhub.mentorship.model.MentorshipStatus;
import br.com.uberhub.mentorship.model.ScheduledSession;
import br.com.uberhub.mentorship.repository.MentorshipRepository;

@ExtendWith(MockitoExtension.class)
class MentorshipScheduleServiceTest {

    private static final Long ID = 1L;
    private static final String MENTOR_ID = "mentor-1";
    private static final String MENTEE_ID = "mentee-1";

    @Mock
    MentorshipRepository repository;

    MentorshipScheduleService service;

    private static ScheduleMentorshipRequest scheduleReq(Instant when) {
        return new ScheduleMentorshipRequest(when, 60, "video", "https://meet.google.com/abc", null, "America/Sao_Paulo");
    }

    private static Mentorship mentorship(MentorshipStatus status) {
        return Mentorship.builder()
                .id(ID)
                .mentorId(MENTOR_ID)
                .menteeId(MENTEE_ID)
                .status(status)
                .build();
    }

    @BeforeEach
    void setUp() {
        service = new MentorshipScheduleService(repository, new MentorshipScheduleMapper());
    }

    private void stubFindAndSave(Mentorship mentorship) {
        when(repository.findById(ID)).thenReturn(Optional.of(mentorship));
        when(repository.save(any(Mentorship.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void schedule_mentorDonoEStatusMatched_agendaERetornaScheduled() {
        Mentorship mentorship = mentorship(MentorshipStatus.MATCHED);
        stubFindAndSave(mentorship);
        Instant when = Instant.now().plus(1, ChronoUnit.DAYS);

        MentorshipScheduleResponse response = service.schedule(ID, scheduleReq(when), MENTOR_ID);

        assertThat(response.status()).isEqualTo(MentorshipStatus.SCHEDULED);
        assertThat(response.scheduledSession().getScheduledAt()).isEqualTo(when);
        assertThat(response.scheduledSession().getConfirmationStatus()).isEqualTo("pending");
    }

    @Test
    void schedule_reagendarAPartirDeScheduled_mantemScheduledEResetaConfirmacao() {
        Mentorship mentorship = mentorship(MentorshipStatus.SCHEDULED);
        mentorship.setScheduledSession(ScheduledSession.builder()
                .scheduledAt(Instant.now())
                .confirmationStatus("confirmed")
                .build());
        stubFindAndSave(mentorship);
        Instant novaData = Instant.now().plus(2, ChronoUnit.DAYS);

        MentorshipScheduleResponse response = service.schedule(ID, scheduleReq(novaData), MENTOR_ID);

        assertThat(response.status()).isEqualTo(MentorshipStatus.SCHEDULED);
        assertThat(response.scheduledSession().getScheduledAt()).isEqualTo(novaData);
        assertThat(response.scheduledSession().getConfirmationStatus()).isEqualTo("pending");
    }

    @Test
    void schedule_outroMentor_lancaNotFoundParaNaoVazarExistencia() {
        when(repository.findById(ID)).thenReturn(Optional.of(mentorship(MentorshipStatus.MATCHED)));

        assertThatThrownBy(() -> service.schedule(ID, scheduleReq(Instant.now()), "outro-mentor"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void schedule_statusCompleted_lancaInvalidStatusTransition() {
        when(repository.findById(ID)).thenReturn(Optional.of(mentorship(MentorshipStatus.COMPLETED)));

        assertThatThrownBy(() -> service.schedule(ID, scheduleReq(Instant.now()), MENTOR_ID))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("errorCode")
                .isEqualTo("invalid_status_transition");
    }

    @Test
    void confirmSchedule_true_mantemScheduledEConfirma() {
        Mentorship mentorship = mentorship(MentorshipStatus.SCHEDULED);
        mentorship.setScheduledSession(ScheduledSession.builder()
                .scheduledAt(Instant.now().plus(1, ChronoUnit.DAYS))
                .confirmationStatus("pending")
                .build());
        stubFindAndSave(mentorship);

        MentorshipScheduleResponse response = service.confirmSchedule(ID, true, MENTEE_ID);

        assertThat(response.status()).isEqualTo(MentorshipStatus.SCHEDULED);
        assertThat(response.scheduledSession().getConfirmationStatus()).isEqualTo("confirmed");
    }

    @Test
    void confirmSchedule_false_voltaParaMatchedERejeita() {
        Mentorship mentorship = mentorship(MentorshipStatus.SCHEDULED);
        mentorship.setScheduledSession(ScheduledSession.builder()
                .scheduledAt(Instant.now().plus(1, ChronoUnit.DAYS))
                .confirmationStatus("pending")
                .build());
        stubFindAndSave(mentorship);

        MentorshipScheduleResponse response = service.confirmSchedule(ID, false, MENTEE_ID);

        assertThat(response.status()).isEqualTo(MentorshipStatus.MATCHED);
        assertThat(response.scheduledSession().getConfirmationStatus()).isEqualTo("rejected");
    }

    @Test
    void confirmSchedule_semSessaoAgendada_lancaNoScheduledSession() {
        when(repository.findById(ID)).thenReturn(Optional.of(mentorship(MentorshipStatus.MATCHED)));

        assertThatThrownBy(() -> service.confirmSchedule(ID, true, MENTEE_ID))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("errorCode")
                .isEqualTo("no_scheduled_session");
    }

    @Test
    void updateStatus_cancelarAPartirDeMatched_ok() {
        stubFindAndSave(mentorship(MentorshipStatus.MATCHED));

        MentorshipScheduleResponse response = service.updateStatus(ID, MentorshipStatus.CANCELLED, MENTEE_ID);

        assertThat(response.status()).isEqualTo(MentorshipStatus.CANCELLED);
    }

    @Test
    void updateStatus_cancelarAPartirDeInProgress_lancaInvalidStatusTransition() {
        when(repository.findById(ID)).thenReturn(Optional.of(mentorship(MentorshipStatus.IN_PROGRESS)));

        assertThatThrownBy(() -> service.updateStatus(ID, MentorshipStatus.CANCELLED, MENTEE_ID))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("errorCode")
                .isEqualTo("invalid_status_transition");
    }

    @Test
    void updateStatus_outroStatusDiferenteDeCancelled_lancaInvalidStatusTransition() {
        when(repository.findById(ID)).thenReturn(Optional.of(mentorship(MentorshipStatus.SCHEDULED)));

        assertThatThrownBy(() -> service.updateStatus(ID, MentorshipStatus.COMPLETED, MENTOR_ID))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("errorCode")
                .isEqualTo("invalid_status_transition");
    }
}
