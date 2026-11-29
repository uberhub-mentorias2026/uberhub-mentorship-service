package br.com.uberhub.mentorship.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.uberhub.mentorship.client.MatchmakingClient;
import br.com.uberhub.mentorship.dto.request.CreateMentorshipRequest;
import br.com.uberhub.mentorship.dto.response.MentorshipResponse;
import br.com.uberhub.mentorship.mapper.MentorshipMapper;
import br.com.uberhub.mentorship.model.Mentorship;
import br.com.uberhub.mentorship.model.MentorshipStatus;
import br.com.uberhub.mentorship.repository.MentorshipRepository;

@ExtendWith(MockitoExtension.class)
class MentorshipServiceTest {

    private static final String MENTOR_ID = "mentor-1";
    private static final String MENTEE_ID = "mentee-1";

    @Mock
    MentorshipRepository repository;

    @Mock
    MatchmakingClient matchmakingClient;

    MentorshipService service;

    @BeforeEach
    void setUp() {
        service = new MentorshipService(
                repository,
                matchmakingClient,
                new MentorshipMapper()
        );
    }

    @Test
    void create_deveCriarMentoriaComMentorEncontrado() {
        List<String> tags = List.of("Java", "Spring");
        CreateMentorshipRequest request =
                new CreateMentorshipRequest("Desenvolvimento Java", tags);

        when(matchmakingClient.findMentorId(tags)).thenReturn(MENTOR_ID);

        when(repository.save(any(Mentorship.class))).thenAnswer(invocation -> {
            Mentorship mentorship = invocation.getArgument(0);
            mentorship.setId(1L);
            return mentorship;
        });

        MentorshipResponse response = service.create(MENTEE_ID, request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.mentorId()).isEqualTo(MENTOR_ID);
        assertThat(response.menteeId()).isEqualTo(MENTEE_ID);
        assertThat(response.topic()).isEqualTo("Desenvolvimento Java");
        assertThat(response.tags()).containsExactlyElementsOf(tags);
        assertThat(response.status()).isEqualTo(MentorshipStatus.PENDING);

        verify(matchmakingClient).findMentorId(tags);
        verify(repository).save(any(Mentorship.class));
    }

    @Test
    void listByMentee_deveRetornarMentoriasDoMentorado() {
        Mentorship mentorship = Mentorship.builder()
                .id(1L)
                .mentorId(MENTOR_ID)
                .menteeId(MENTEE_ID)
                .topic("Java")
                .status(MentorshipStatus.PENDING)
                .build();

        when(repository.findByMenteeId(MENTEE_ID))
                .thenReturn(List.of(mentorship));

        List<MentorshipResponse> responses = service.listByMentee(MENTEE_ID);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).menteeId()).isEqualTo(MENTEE_ID);
        assertThat(responses.get(0).topic()).isEqualTo("Java");

        verify(repository).findByMenteeId(MENTEE_ID);
    }

    @Test
    void listByMentor_deveRetornarMentoriasDoMentor() {
        Mentorship mentorship = Mentorship.builder()
                .id(1L)
                .mentorId(MENTOR_ID)
                .menteeId(MENTEE_ID)
                .topic("Spring Boot")
                .status(MentorshipStatus.PENDING)
                .build();

        when(repository.findByMentorId(MENTOR_ID))
                .thenReturn(List.of(mentorship));

        List<MentorshipResponse> responses = service.listByMentor(MENTOR_ID);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).mentorId()).isEqualTo(MENTOR_ID);
        assertThat(responses.get(0).topic()).isEqualTo("Spring Boot");

        verify(repository).findByMentorId(MENTOR_ID);
    }

    @Test
    void listByMentee_semMentorias_deveRetornarListaVazia() {
        when(repository.findByMenteeId(MENTEE_ID)).thenReturn(List.of());

        List<MentorshipResponse> responses = service.listByMentee(MENTEE_ID);

        assertThat(responses).isEmpty();
    }
}