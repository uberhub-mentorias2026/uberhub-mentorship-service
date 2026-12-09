package br.com.uberhub.mentorship.dto.request;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import jakarta.validation.constraints.NotNull;

public record ScheduleMentorshipRequest(
        @NotNull(message = "é obrigatório")
        @JsonAlias("dateTime")
        @JsonDeserialize(using = FlexibleInstantDeserializer.class)
        Instant scheduledAt,
        Integer duration,
        String format,
        String meetingLink,
        String location,
        String timezone) {
}