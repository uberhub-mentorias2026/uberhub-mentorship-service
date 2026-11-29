package br.com.uberhub.mentorship.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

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
import br.com.uberhub.mentorship.repository.MentorshipRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MentorshipControllerTest {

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
                .jwt(j -> j.subject(userId))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private Long criarMentoria(String mentorId, String menteeId, String topic) {
        Mentorship mentorship = Mentorship.builder()
                .mentorId(mentorId)
                .menteeId(menteeId)
                .topic(topic)
                .tags(List.of("Java"))
                .status(MentorshipStatus.PENDING)
                .build();

        return repository.save(mentorship).getId();
    }

    // ---------- POST /api/v1/mentorships ----------

    @Test
    void create_comoMentee_retorna200ECriaMentoria() throws Exception {
        mvc.perform(post("/api/v1/mentorships")
                        .with(como("MENTEE", MENTEE_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "topic": "Desenvolvimento Java",
                                    "tags": ["Java", "Spring"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mentorId").value("mentor-stub-001"))
                .andExpect(jsonPath("$.menteeId").value(MENTEE_ID))
                .andExpect(jsonPath("$.topic").value("Desenvolvimento Java"))
                .andExpect(jsonPath("$.tags[0]").value("Java"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        assertThat(repository.findByMenteeId(MENTEE_ID)).hasSize(1);
    }

    @Test
    void create_comoMentor_retorna403() throws Exception {
        mvc.perform(post("/api/v1/mentorships")
                        .with(como("MENTOR", MENTOR_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "topic": "Java",
                                    "tags": ["Java"]
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void create_semToken_retorna401() throws Exception {
        mvc.perform(post("/api/v1/mentorships")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "topic": "Java",
                                    "tags": ["Java"]
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void create_semTags_retorna400() throws Exception {
        mvc.perform(post("/api/v1/mentorships")
                        .with(como("MENTEE", MENTEE_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "topic": "Java",
                                    "tags": []
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    // ---------- GET /api/v1/mentorships/mentee ----------

    @Test
    void listByMentee_retornaSomenteMentoriasDoUsuario() throws Exception {
        criarMentoria(MENTOR_ID, MENTEE_ID, "Java");
        criarMentoria(MENTOR_ID, "outro-mentee", "Python");

        mvc.perform(get("/api/v1/mentorships/mentee")
                        .with(como("MENTEE", MENTEE_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].menteeId").value(MENTEE_ID))
                .andExpect(jsonPath("$[0].topic").value("Java"));
    }

    @Test
    void listByMentee_comoMentor_retorna403() throws Exception {
        mvc.perform(get("/api/v1/mentorships/mentee")
                        .with(como("MENTOR", MENTOR_ID)))
                .andExpect(status().isForbidden());
    }

    // ---------- GET /api/v1/mentorships/mentor ----------

    @Test
    void listByMentor_retornaSomenteMentoriasDoUsuario() throws Exception {
        criarMentoria(MENTOR_ID, MENTEE_ID, "Java");
        criarMentoria("outro-mentor", MENTEE_ID, "Python");

        mvc.perform(get("/api/v1/mentorships/mentor")
                        .with(como("MENTOR", MENTOR_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].mentorId").value(MENTOR_ID))
                .andExpect(jsonPath("$[0].topic").value("Java"));
    }

    @Test
    void listByMentor_comoMentee_retorna403() throws Exception {
        mvc.perform(get("/api/v1/mentorships/mentor")
                        .with(como("MENTEE", MENTEE_ID)))
                .andExpect(status().isForbidden());
    }
}