package br.com.uberhub.mentorship.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import br.com.uberhub.mentorship.client.AdminClient;
import br.com.uberhub.mentorship.client.MatchmakingClient;
import br.com.uberhub.mentorship.client.ProfileClient;
import br.com.uberhub.mentorship.client.dto.ExternalModels.ExternalVoucherDto;
import br.com.uberhub.mentorship.client.dto.ExternalModels.MatchmakingResponse;
import br.com.uberhub.mentorship.client.dto.ExternalModels.MentorProfileDto;
import br.com.uberhub.mentorship.model.Mentorship;
import br.com.uberhub.mentorship.model.MentorshipStatus;
import br.com.uberhub.mentorship.repository.ChangeRequestRepository;
import br.com.uberhub.mentorship.repository.FeedbackRepository;
import br.com.uberhub.mentorship.repository.MentorshipRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MentorshipControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MentorshipRepository repository;

    @Autowired
    private FeedbackRepository feedbackRepository;

    @Autowired
    private ChangeRequestRepository changeRequestRepository;

    @MockBean
    private AdminClient adminClient;

    @MockBean
    private ProfileClient profileClient;

    @MockBean
    private MatchmakingClient matchmakingClient;

    @BeforeEach
    void cleanDb() {
        changeRequestRepository.deleteAll();
        feedbackRepository.deleteAll();
        repository.deleteAll();
    }

    @Test
    void fullFlowCreateListFeedbackAndChangeRequest() throws Exception {
        when(adminClient.getMyVouchers(any())).thenReturn(List.of(
                new ExternalVoucherDto("v-100", "MNT-100", "mentee-1", 100, "redeemed", true, "2027-05-01T00:00:00")));
        when(profileClient.getApprovedMentors(any())).thenReturn(List.of(
                new MentorProfileDto("mentor-1", "Bio", List.of("Java"), "https://cal", "APPROVED")));
        when(matchmakingClient.findBestMentor(eq("mentee-1"), any(), anyList(), any()))
                .thenReturn(Optional.of(new MatchmakingResponse("mentor-1", 0.88, "high")));

        String createBody = """
                {
                  "preferences": {
                    "expertise": ["Java", "Spring Boot"],
                    "availableTimes": ["Noite"],
                    "preferredLanguage": "pt-BR",
                    "sessionFormat": "online"
                  }
                }
                """;

        mockMvc.perform(post("/api/v1/mentorships")
                        .with(jwt().jwt(j -> j.claim("userId", "mentee-1").subject("mentee@test.com"))
                                .authorities(new SimpleGrantedAuthority("ROLE_MENTEE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("matched"))
                .andExpect(jsonPath("$.mentorId").value("mentor-1"));

        mockMvc.perform(get("/api/v1/mentorships/mentee")
                        .with(jwt().jwt(j -> j.claim("userId", "mentee-1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        Mentorship saved = repository.findAll().get(0);
        saved.setStatus(MentorshipStatus.SCHEDULED);
        repository.save(saved);

        mockMvc.perform(post("/api/v1/mentorships/" + saved.getId() + "/feedback/mentor")
                        .with(jwt().jwt(j -> j.claim("userId", "mentor-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_MENTOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sessionCompleted\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("in_progress"));

        mockMvc.perform(post("/api/v1/mentorships/" + saved.getId() + "/feedback/mentee")
                        .with(jwt().jwt(j -> j.claim("userId", "mentee-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_MENTEE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"feedback\":\"Ótima mentoria\",\"mentorHelpfulness\":5,\"goalAchievement\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("completed"))
                .andExpect(jsonPath("$.menteeFeedbackSubmitted").value(true));
    }
}
