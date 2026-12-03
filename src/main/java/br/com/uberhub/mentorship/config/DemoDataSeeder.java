package br.com.uberhub.mentorship.config;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.uberhub.mentorship.model.Feedback;
import br.com.uberhub.mentorship.model.Mentorship;
import br.com.uberhub.mentorship.model.MentorshipPreferences;
import br.com.uberhub.mentorship.model.MentorshipStatus;
import br.com.uberhub.mentorship.model.ScheduledSession;
import br.com.uberhub.mentorship.model.Voucher;
import br.com.uberhub.mentorship.model.VoucherStatus;
import br.com.uberhub.mentorship.repository.FeedbackRepository;
import br.com.uberhub.mentorship.repository.MentorshipRepository;
import br.com.uberhub.mentorship.repository.VoucherRepository;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final VoucherRepository voucherRepository;
    private final MentorshipRepository mentorshipRepository;
    private final FeedbackRepository feedbackRepository;

    public DemoDataSeeder(VoucherRepository voucherRepository,
                          MentorshipRepository mentorshipRepository,
                          FeedbackRepository feedbackRepository) {
        this.voucherRepository = voucherRepository;
        this.mentorshipRepository = mentorshipRepository;
        this.feedbackRepository = feedbackRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedVouchers();
        seedMentorships();
    }

    private void seedVouchers() {
        if (voucherRepository.count() > 0) {
            return;
        }
        voucherRepository.saveAll(List.of(
                Voucher.builder()
                        .code("DEMO-0001-AAAA")
                        .status(VoucherStatus.AVAILABLE)
                        .ownerId("mentor-demo-1")
                        .build(),
                Voucher.builder()
                        .code("MNT-DEMO0002")
                        .status(VoucherStatus.AVAILABLE)
                        .ownerId("mentor-demo-1")
                        .build(),
                Voucher.builder()
                        .code("DEMO-0003-CCCC")
                        .status(VoucherStatus.REDEEMED)
                        .ownerId("mentor-demo-1")
                        .redeemedBy("mentee-demo-1")
                        .redeemedAt(Instant.now().minus(1, ChronoUnit.DAYS))
                        .build()
        ));
        log.info("Seed de demonstração: 3 vouchers criados (DEMO-0001-AAAA, MNT-DEMO0002, DEMO-0003-CCCC).");
    }

    private void seedMentorships() {
        if (mentorshipRepository.count() > 0) {
            return;
        }

        Mentorship matched = mentorshipRepository.save(Mentorship.builder()
                .menteeId("mentee-demo-1")
                .mentorId("mentor-demo-1")
                .voucherId("v-demo-001")
                .status(MentorshipStatus.MATCHED)
                .matchingScore(0.89)
                .preferences(MentorshipPreferences.builder()
                        .expertise(List.of("Java", "Spring Boot", "Arquitetura"))
                        .availableTimes(List.of("Terça 19:00", "Quinta 20:00"))
                        .preferredLanguage("pt-BR")
                        .sessionFormat("online")
                        .build())
                .build());

        Mentorship scheduled = mentorshipRepository.save(Mentorship.builder()
                .menteeId("mentee-demo-2")
                .mentorId("mentor-demo-1")
                .voucherId("v-demo-002")
                .status(MentorshipStatus.SCHEDULED)
                .matchingScore(0.85)
                .preferences(MentorshipPreferences.builder()
                        .expertise(List.of("Carreira", "Backend"))
                        .availableTimes(List.of("Quarta 18:30"))
                        .preferredLanguage("pt-BR")
                        .sessionFormat("online")
                        .build())
                .scheduledSession(ScheduledSession.builder()
                        .scheduledAt(Instant.now().plus(2, ChronoUnit.DAYS))
                        .duration(60)
                        .format("online")
                        .meetingLink("https://meet.google.com/uberhub-demo-session")
                        .timezone("America/Sao_Paulo")
                        .confirmationStatus("confirmed")
                        .build())
                .build());

        Mentorship completed = mentorshipRepository.save(Mentorship.builder()
                .menteeId("mentee-demo-3")
                .mentorId("mentor-demo-2")
                .voucherId("v-demo-003")
                .status(MentorshipStatus.COMPLETED)
                .matchingScore(0.92)
                .menteeFeedbackSubmitted(true)
                .preferences(MentorshipPreferences.builder()
                        .expertise(List.of("Cloud", "DevOps"))
                        .availableTimes(List.of("Sábado 10:00"))
                        .preferredLanguage("pt-BR")
                        .sessionFormat("online")
                        .build())
                .scheduledSession(ScheduledSession.builder()
                        .scheduledAt(Instant.now().minus(3, ChronoUnit.DAYS))
                        .duration(60)
                        .format("online")
                        .meetingLink("https://meet.google.com/uberhub-demo-completed")
                        .timezone("America/Sao_Paulo")
                        .confirmationStatus("confirmed")
                        .build())
                .build());

        feedbackRepository.saveAll(List.of(
                Feedback.builder()
                        .mentorshipId(completed.getId())
                        .authorId("mentor-demo-2")
                        .type("mentor")
                        .sessionCompleted(true)
                        .build(),
                Feedback.builder()
                        .mentorshipId(completed.getId())
                        .authorId("mentee-demo-3")
                        .type("mentee")
                        .rating(5)
                        .feedback("Mentoria extremamente prática e objetiva!")
                        .mentorHelpfulness(5)
                        .goalAchievement(5)
                        .build()
        ));

        log.info("Seed de demonstração: 3 mentorias criadas (ids={}, {}, {}).",
                matched.getId(), scheduled.getId(), completed.getId());
    }
}
