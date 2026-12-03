package br.com.uberhub.mentorship.model;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.JoinColumn;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Embeddable
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MentorshipPreferences {

    @ElementCollection(fetch = jakarta.persistence.FetchType.EAGER)
    @CollectionTable(name = "mentorship_expertise", joinColumns = @JoinColumn(name = "mentorship_id"))
    @Column(name = "expertise", length = 100)
    @Builder.Default
    private List<String> expertise = new ArrayList<>();

    @ElementCollection(fetch = jakarta.persistence.FetchType.EAGER)
    @CollectionTable(name = "mentorship_available_times", joinColumns = @JoinColumn(name = "mentorship_id"))
    @Column(name = "available_time", length = 100)
    @Builder.Default
    private List<String> availableTimes = new ArrayList<>();

    @Column(name = "preferred_language", length = 32)
    private String preferredLanguage;

    @Column(name = "preferred_session_format", length = 32)
    private String sessionFormat;
}
