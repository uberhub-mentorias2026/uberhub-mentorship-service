package br.com.uberhub.mentorship.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import br.com.uberhub.mentorship.model.Mentorship;
import br.com.uberhub.mentorship.model.MentorshipStatus;
import br.com.uberhub.mentorship.model.ScheduledSession;
import br.com.uberhub.mentorship.repository.MentorshipRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MentorshipScheduleControllerTest {

    private static final String MENTOR_ID = "mentor-1";
    private static final String MENTEE_ID = "mentee-1";

    @Autowired
    MockMvc mvc;

    @Autowired
    MentorshipRepository repository;

    @BeforeEach
    void limparBanco() {
        repository.deleteAll();
    }

    private static RequestPostProcessor como(String role, String userId) {
        return jwt()
                .jwt(j -> j.subject(userId + "@teste.com").claim("userId", userId))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private Long criarMentoria(MentorshipStatus status) {
        Mentorship mentorship = Mentorship.builder()
                .mentorId(MENTOR_ID)
                .menteeId(MENTEE_ID)
                .status(status)
                .build();
        return repository.save(mentorship).getId();
    }

    @Test
    void schedule_comoMentorDono_retorna200EAgenda() throws Exception {
        Long id = criarMentoria(MentorshipStatus.MATCHED);
        String dataFutura = Instant.now().plus(2, ChronoUnit.DAYS).toString();

        mvc.perform(put("/api/v1/mentorships/" + id + "/schedule")
                        .with(como("MENTOR", MENTOR_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "scheduledAt": "%s",
                                  "duration": 60,
                                  "format": "video",
                                  "meetingLink": "https://meet.google.com/xyz",
                                  "timezone": "America/Sao_Paulo"
                                }
                                """.formatted(dataFutura)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("scheduled"))
                .andExpect(jsonPath("$.scheduledSession.confirmationStatus").value("pending"));

        assertThat(repository.findById(id).orElseThrow().getStatus()).isEqualTo(MentorshipStatus.SCHEDULED);
    }

    @Test
    void schedule_comoOutroMentor_retorna404() throws Exception {
        Long id = criarMentoria(MentorshipStatus.MATCHED);
        String dataFutura = Instant.now().plus(2, ChronoUnit.DAYS).toString();

        mvc.perform(put("/api/v1/mentorships/" + id + "/schedule")
                        .with(como("MENTOR", "outro-mentor"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scheduledAt\":\"" + dataFutura + "\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void confirmSchedule_confirmar_retorna200EMantemScheduled() throws Exception {
        Long id = criarMentoria(MentorshipStatus.SCHEDULED);
        Mentorship m = repository.findById(id).orElseThrow();
        m.setScheduledSession(ScheduledSession.builder()
                .scheduledAt(Instant.now().plus(1, ChronoUnit.DAYS))
                .confirmationStatus("pending")
                .build());
        repository.save(m);

        mvc.perform(post("/api/v1/mentorships/" + id + "/schedule/confirm")
                        .with(como("MENTEE", MENTEE_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"confirmed\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("scheduled"))
                .andExpect(jsonPath("$.scheduledSession.confirmationStatus").value("confirmed"));
    }

    @Test
    void confirmSchedule_recusar_voltaParaMatched() throws Exception {
        Long id = criarMentoria(MentorshipStatus.SCHEDULED);
        Mentorship m = repository.findById(id).orElseThrow();
        m.setScheduledSession(ScheduledSession.builder()
                .scheduledAt(Instant.now().plus(1, ChronoUnit.DAYS))
                .confirmationStatus("pending")
                .build());
        repository.save(m);

        mvc.perform(post("/api/v1/mentorships/" + id + "/schedule/confirm")
                        .with(como("MENTEE", MENTEE_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"confirmed\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("matched"))
                .andExpect(jsonPath("$.scheduledSession.confirmationStatus").value("rejected"));
    }

    @Test
    void confirmSchedule_semAgendamento_retorna400ComCodigoNoScheduledSession() throws Exception {
        Long id = criarMentoria(MentorshipStatus.MATCHED);

        mvc.perform(post("/api/v1/mentorships/" + id + "/schedule/confirm")
                        .with(como("MENTEE", MENTEE_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"confirmed\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("no_scheduled_session"))
                .andExpect(jsonPath("$.path").value("/api/v1/mentorships/" + id + "/schedule/confirm"));
    }

    @Test
    void updateStatus_cancelarComoMentor_retorna200() throws Exception {
        Long id = criarMentoria(MentorshipStatus.MATCHED);

        mvc.perform(put("/api/v1/mentorships/" + id + "/status")
                        .with(como("MENTOR", MENTOR_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"cancelled\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("cancelled"));
    }

    @Test
    void updateStatus_statusInvalido_retorna400InvalidStatusTransition() throws Exception {
        Long id = criarMentoria(MentorshipStatus.MATCHED);

        mvc.perform(put("/api/v1/mentorships/" + id + "/status")
                        .with(como("MENTOR", MENTOR_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"completed\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_status_transition"));
    }
}
