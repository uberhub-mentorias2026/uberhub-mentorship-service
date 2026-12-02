package br.com.uberhub.mentorship.model;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum MentorshipStatus {
    PENDING_MATCH("pending_match"),
    MATCHED("matched"),
    SCHEDULED("scheduled"),
    IN_PROGRESS("in_progress"),
    COMPLETED("completed"),
    CHANGE_REQUESTED("change_requested"),
    CANCELLED("cancelled");

    private static final Map<MentorshipStatus, Set<MentorshipStatus>> ALLOWED_TRANSITIONS = Map.of(
            PENDING_MATCH, EnumSet.of(MATCHED, CANCELLED),
            MATCHED, EnumSet.of(SCHEDULED, CHANGE_REQUESTED, CANCELLED),
            SCHEDULED, EnumSet.of(SCHEDULED, MATCHED, IN_PROGRESS, CHANGE_REQUESTED, CANCELLED),
            IN_PROGRESS, EnumSet.of(COMPLETED, CHANGE_REQUESTED),
            CHANGE_REQUESTED, EnumSet.of(PENDING_MATCH, MATCHED, SCHEDULED, CANCELLED),
            COMPLETED, EnumSet.noneOf(MentorshipStatus.class),
            CANCELLED, EnumSet.noneOf(MentorshipStatus.class)
    );

    private final String value;

    MentorshipStatus(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    public boolean canTransitionTo(MentorshipStatus target) {
        if (target == null) {
            return false;
        }
        return ALLOWED_TRANSITIONS.getOrDefault(this, EnumSet.noneOf(MentorshipStatus.class)).contains(target);
    }

    @JsonCreator
    public static MentorshipStatus fromValue(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        for (MentorshipStatus status : values()) {
            if (status.value.equalsIgnoreCase(raw.trim()) || status.name().equalsIgnoreCase(raw.trim())) {
                return status;
            }
        }
        throw new IllegalArgumentException("Status de mentoria inválido: " + raw);
    }
}
