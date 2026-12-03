package br.com.uberhub.mentorship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
import br.com.uberhub.mentorship.model.Mentorship;
import br.com.uberhub.mentorship.model.MentorshipStatus;
import br.com.uberhub.mentorship.repository.ChangeRequestRepository;
import br.com.uberhub.mentorship.repository.FeedbackRepository;
import br.com.uberhub.mentorship.repository.MentorshipRepository;

@ExtendWith(MockitoExtension.class)
class MentorshipServiceTest {

    @Mock
    private MentorshipRepository repository;
    @Mock
    private FeedbackRepository feedbackRepository;
    @Mock
    private ChangeRequestRepository changeRequestRepository;
    @Mock
    private AdminClient adminClient;
    @Mock
    private ProfileClient profileClient;
    @Mock
    private MatchmakingClient matchmakingClient;

    private MentorshipService service;

    @BeforeEach
    void setUp() {
        service = new MentorshipService(
                repository,
                feedbackRepository,
                changeRequestRepository,
                adminClient,
                profileClient,
                matchmakingClient);
    }

    @Test
    void createShouldConsumeVoucherAndMatchMentor() {
        CreateMentorshipRequest req = new CreateMentorshipRequest(
                null,
                new CreateMentorshipRequest.PreferencesRequest(
                        List.of("Java"), List.of("Noturno"), "pt-BR", "online"));

        when(adminClient.getMyVouchers("Bearer tok")).thenReturn(List.of(
                new ExternalVoucherDto("v-1", "MNT-1", "mentee-1", 100, "redeemed", true, "2027-05-01T00:00:00")));
        when(repository.save(any(Mentorship.class))).thenAnswer(inv -> {
            Mentorship m = inv.getArgument(0);
            if (m.getId() == null) {
                m.setId(10L);
            }
            return m;
        });
        when(profileClient.getApprovedMentors("Bearer tok")).thenReturn(List.of(
                new MentorProfileDto("mentee-1", "Self", List.of("Java"), null, "APPROVED"),
                new MentorProfileDto("mentor-1", "Bio", List.of("Java"), "https://cal", "APPROVED")));
        when(matchmakingClient.findBestMentor(eq("mentee-1"), any(), anyList(), eq("Bearer tok")))
                .thenReturn(Optional.of(new MatchmakingResponse("mentor-1", 0.91, "high")));

        MentorshipResponse res = service.create("mentee-1", req, "Bearer tok");

        verify(adminClient).consumeVoucher("v-1", "Bearer tok");
        assertEquals(MentorshipStatus.MATCHED, res.status());
        assertEquals("mentor-1", res.mentorId());
        assertEquals(0.91, res.matchingScore());
    }

    @Test
    void createShouldStayPendingMatchWhenMatchmakingReturnsEmpty() {
        CreateMentorshipRequest req = new CreateMentorshipRequest(
                "v-explicit",
                new CreateMentorshipRequest.PreferencesRequest(List.of("Java"), List.of(), "pt-BR", "online"));

        when(repository.save(any(Mentorship.class))).thenAnswer(inv -> {
            Mentorship m = inv.getArgument(0);
            m.setId(11L);
            return m;
        });
        when(profileClient.getApprovedMentors("Bearer tok")).thenReturn(List.of(
                new MentorProfileDto("mentor-1", "Bio", List.of("Java"), null, "APPROVED")));
        when(matchmakingClient.findBestMentor(any(), any(), anyList(), any()))
                .thenReturn(Optional.empty());

        MentorshipResponse res = service.create("mentee-1", req, "Bearer tok");

        verify(adminClient).consumeVoucher("v-explicit", "Bearer tok");
        assertEquals(MentorshipStatus.PENDING_MATCH, res.status());
        assertNull(res.mentorId());
    }

    @Test
    void createShouldFailWhenNoRedeemedVoucherExists() {
        CreateMentorshipRequest req = new CreateMentorshipRequest(
                null,
                new CreateMentorshipRequest.PreferencesRequest(List.of("Java"), List.of(), "pt-BR", "online"));
        when(adminClient.getMyVouchers("Bearer tok")).thenReturn(List.of());

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.create("mentee-1", req, "Bearer tok"));
        assertEquals("voucher_required", ex.getErrorCode());
    }

    @Test
    void mentorFeedbackShouldMoveScheduledToInProgress() {
        Mentorship m = Mentorship.builder()
                .id(20L).menteeId("mentee-1").mentorId("mentor-1").status(MentorshipStatus.SCHEDULED).build();
        when(repository.findById(20L)).thenReturn(Optional.of(m));
        when(repository.save(any(Mentorship.class))).thenAnswer(inv -> inv.getArgument(0));

        MentorshipResponse res = service.submitMentorFeedback(20L, "mentor-1", new MentorFeedbackRequest(true));

        assertEquals(MentorshipStatus.IN_PROGRESS, res.status());
        verify(feedbackRepository).save(any());
    }

    @Test
    void menteeFeedbackShouldCompleteAndCreateRewardVoucherWhenHighScore() {
        Mentorship m = Mentorship.builder()
                .id(30L).menteeId("mentee-1").mentorId("mentor-1").status(MentorshipStatus.IN_PROGRESS).build();
        when(repository.findById(30L)).thenReturn(Optional.of(m));
        when(feedbackRepository.existsByMentorshipIdAndType(30L, "mentee")).thenReturn(false);
        when(repository.save(any(Mentorship.class))).thenAnswer(inv -> inv.getArgument(0));

        MentorshipResponse res = service.submitMenteeFeedback(
                30L, "mentee-1", new MenteeFeedbackRequest(5, "Excelente!", 5, 4));

        assertEquals(MentorshipStatus.COMPLETED, res.status());
        assertTrue(res.menteeFeedbackSubmitted());
        verify(adminClient).createRewardVoucher("mentee-1");
    }

    @Test
    void menteeFeedbackShouldNotCreateRewardWhenScoreBelowThreshold() {
        Mentorship m = Mentorship.builder()
                .id(31L).menteeId("mentee-1").mentorId("mentor-1").status(MentorshipStatus.IN_PROGRESS).build();
        when(repository.findById(31L)).thenReturn(Optional.of(m));
        when(feedbackRepository.existsByMentorshipIdAndType(31L, "mentee")).thenReturn(false);
        when(repository.save(any(Mentorship.class))).thenAnswer(inv -> inv.getArgument(0));

        service.submitMenteeFeedback(31L, "mentee-1", new MenteeFeedbackRequest(3, "Bom", 4, 3));

        verify(adminClient, never()).createRewardVoucher(any());
    }

    @Test
    void menteeFeedbackShouldRejectDuplicateSubmission() {
        Mentorship m = Mentorship.builder()
                .id(32L).menteeId("mentee-1").mentorId("mentor-1")
                .status(MentorshipStatus.COMPLETED).menteeFeedbackSubmitted(true).build();
        when(repository.findById(32L)).thenReturn(Optional.of(m));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.submitMenteeFeedback(32L, "mentee-1", new MenteeFeedbackRequest(5, "Top", 5, 5)));
        assertEquals("feedback_already_submitted", ex.getErrorCode());
    }

    @Test
    void requestChangeShouldTransitionAndPersistChangeRequest() {
        Mentorship m = Mentorship.builder()
                .id(40L).menteeId("mentee-1").mentorId("mentor-1").status(MentorshipStatus.MATCHED).build();
        when(repository.findById(40L)).thenReturn(Optional.of(m));
        when(repository.save(any(Mentorship.class))).thenAnswer(inv -> inv.getArgument(0));

        MentorshipResponse res = service.requestChange(
                40L, "mentee-1", new ChangeRequestDto("mentor", "Horário incompatível"));

        assertEquals(MentorshipStatus.CHANGE_REQUESTED, res.status());
        verify(changeRequestRepository).save(any());
        assertNotNull(res);
    }

    @Test
    void shouldReturnNotFoundWhenThirdPartyAccessesMentorship() {
        Mentorship m = Mentorship.builder()
                .id(50L).menteeId("mentee-1").mentorId("mentor-1").status(MentorshipStatus.MATCHED).build();
        when(repository.findById(50L)).thenReturn(Optional.of(m));

        assertThrows(NotFoundException.class,
                () -> service.requestChange(50L, "outro-mentee", new ChangeRequestDto("mentor", "Motivo")));
    }
}
