package br.com.uberhub.mentorship.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.uberhub.mentorship.dto.request.ConfirmScheduleRequest;
import br.com.uberhub.mentorship.dto.request.ScheduleMentorshipRequest;
import br.com.uberhub.mentorship.dto.request.UpdateMentorshipStatusRequest;
import br.com.uberhub.mentorship.dto.response.MentorshipScheduleResponse;
import br.com.uberhub.mentorship.security.CurrentUser;
import br.com.uberhub.mentorship.service.MentorshipScheduleService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/mentorships")
public class MentorshipScheduleController {

    private final MentorshipScheduleService service;

    public MentorshipScheduleController(MentorshipScheduleService service) {
        this.service = service;
    }

    /** Mentor registra (ou reagenda) a sessão da mentoria. */
    @PutMapping("/{id}/schedule")
    @PreAuthorize("hasRole('MENTOR')")
    public MentorshipScheduleResponse schedule(@PathVariable Long id,
                                               @Valid @RequestBody ScheduleMentorshipRequest request,
                                               @AuthenticationPrincipal Jwt jwt) {
        return service.schedule(id, request, CurrentUser.id(jwt));
    }

    /** Mentorado confirma ou recusa o agendamento proposto pelo mentor. */
    @PostMapping("/{id}/schedule/confirm")
    @PreAuthorize("hasRole('MENTEE')")
    public MentorshipScheduleResponse confirmSchedule(@PathVariable Long id,
                                                      @Valid @RequestBody ConfirmScheduleRequest request,
                                                      @AuthenticationPrincipal Jwt jwt) {
        return service.confirmSchedule(id, request.confirmed(), CurrentUser.id(jwt));
    }

    /** Atualiza o status da mentoria (contrato README 5.4: apenas {"status":"cancelled"}). */
    @PutMapping("/{id}/status")
    @PreAuthorize("isAuthenticated()")
    public MentorshipScheduleResponse updateStatus(@PathVariable Long id,
                                                   @Valid @RequestBody UpdateMentorshipStatusRequest request,
                                                   @AuthenticationPrincipal Jwt jwt) {
        return service.updateStatus(id, request.status(), CurrentUser.id(jwt));
    }
}
