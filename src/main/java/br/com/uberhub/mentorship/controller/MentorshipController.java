package br.com.uberhub.mentorship.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.uberhub.mentorship.dto.request.ChangeRequestDto;
import br.com.uberhub.mentorship.dto.request.CreateMentorshipRequest;
import br.com.uberhub.mentorship.dto.request.MenteeFeedbackRequest;
import br.com.uberhub.mentorship.dto.request.MentorFeedbackRequest;
import br.com.uberhub.mentorship.dto.response.MentorshipResponse;
import br.com.uberhub.mentorship.security.CurrentUser;
import br.com.uberhub.mentorship.service.MentorshipService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/mentorships")
public class MentorshipController {

    private final MentorshipService service;

    public MentorshipController(MentorshipService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "mentorship-service");
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MENTEE')")
    public MentorshipResponse create(@AuthenticationPrincipal Jwt jwt,
                                     @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
                                     @Valid @RequestBody CreateMentorshipRequest request) {
        return service.create(CurrentUser.id(jwt), request, authorization != null ? authorization : "");
    }

    @GetMapping("/mentee")
    public List<MentorshipResponse> listByMentee(@AuthenticationPrincipal Jwt jwt) {
        return service.listByMentee(CurrentUser.id(jwt));
    }

    @GetMapping("/mentor")
    public List<MentorshipResponse> listByMentor(@AuthenticationPrincipal Jwt jwt) {
        return service.listByMentor(CurrentUser.id(jwt));
    }

    @PostMapping("/{id}/feedback/mentor")
    @PreAuthorize("hasRole('MENTOR')")
    public MentorshipResponse mentorFeedback(@PathVariable Long id,
                                             @AuthenticationPrincipal Jwt jwt,
                                             @Valid @RequestBody MentorFeedbackRequest request) {
        return service.submitMentorFeedback(id, CurrentUser.id(jwt), request);
    }

    @PostMapping("/{id}/feedback/mentee")
    @PreAuthorize("hasRole('MENTEE')")
    public MentorshipResponse menteeFeedback(@PathVariable Long id,
                                             @AuthenticationPrincipal Jwt jwt,
                                             @Valid @RequestBody MenteeFeedbackRequest request) {
        return service.submitMenteeFeedback(id, CurrentUser.id(jwt), request);
    }

    @PostMapping("/{id}/request-change")
    @PreAuthorize("hasRole('MENTEE')")
    public MentorshipResponse requestChange(@PathVariable Long id,
                                            @AuthenticationPrincipal Jwt jwt,
                                            @Valid @RequestBody ChangeRequestDto request) {
        return service.requestChange(id, CurrentUser.id(jwt), request);
    }
}