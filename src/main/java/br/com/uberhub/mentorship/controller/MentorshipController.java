package br.com.uberhub.mentorship.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.uberhub.mentorship.dto.request.CreateMentorshipRequest;
import br.com.uberhub.mentorship.dto.response.MentorshipResponse;
import br.com.uberhub.mentorship.service.MentorshipService;

@RestController
@RequestMapping("/api/v1/mentorships")
public class MentorshipController {

    private final MentorshipService service;

    public MentorshipController(MentorshipService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasRole('MENTEE')")
    public MentorshipResponse create(
            @Valid @RequestBody CreateMentorshipRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return service.create(jwt.getSubject(), request);
    }

    @GetMapping("/mentee")
    @PreAuthorize("hasRole('MENTEE')")
    public List<MentorshipResponse> listByMentee(
            @AuthenticationPrincipal Jwt jwt) {

        return service.listByMentee(jwt.getSubject());
    }

    @GetMapping("/mentor")
    @PreAuthorize("hasRole('MENTOR')")
    public List<MentorshipResponse> listByMentor(
            @AuthenticationPrincipal Jwt jwt) {

        return service.listByMentor(jwt.getSubject());
    }
}
