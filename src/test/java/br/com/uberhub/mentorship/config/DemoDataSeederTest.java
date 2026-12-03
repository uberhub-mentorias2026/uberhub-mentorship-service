package br.com.uberhub.mentorship.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import br.com.uberhub.mentorship.repository.FeedbackRepository;
import br.com.uberhub.mentorship.repository.MentorshipRepository;
import br.com.uberhub.mentorship.repository.VoucherRepository;

@SpringBootTest
@ActiveProfiles("test")
class DemoDataSeederTest {

    @Autowired
    private VoucherRepository voucherRepository;

    @Autowired
    private MentorshipRepository mentorshipRepository;

    @Autowired
    private FeedbackRepository feedbackRepository;

    @BeforeEach
    void clean() {
        feedbackRepository.deleteAll();
        mentorshipRepository.deleteAll();
        voucherRepository.deleteAll();
    }

    @Test
    void runShouldPopulateDemoDataIdempotently() {
        DemoDataSeeder seeder = new DemoDataSeeder(voucherRepository, mentorshipRepository, feedbackRepository);

        seeder.run(null);
        assertEquals(3, voucherRepository.count());
        assertEquals(3, mentorshipRepository.count());
        assertEquals(2, feedbackRepository.count());

        seeder.run(null);
        assertEquals(3, voucherRepository.count());
        assertEquals(3, mentorshipRepository.count());
        assertEquals(2, feedbackRepository.count());
    }
}
