package br.com.uberhub.mentorship.dto.request;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

public record CreateMentorshipRequest(

        @NotBlank(message = "O tópico é obrigatório")
        String topic,

        @NotEmpty(message = "Informe pelo menos uma tag")
        List<@NotBlank(message = "A tag não pode estar vazia") String> tags

) {
}
