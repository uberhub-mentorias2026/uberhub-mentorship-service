package br.com.uberhub.mentorship.dto.request;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

public class FlexibleInstantDeserializer extends JsonDeserializer<Instant> {

    private static final ZoneId DEFAULT_ZONE = ZoneId.of("America/Sao_Paulo");

    @Override
    public Instant deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        String text = p.getText();
        if (text == null || text.isBlank()) {
            return null;
        }
        String trimmed = text.trim();
        try {
            return Instant.parse(trimmed);
        } catch (DateTimeParseException ignored) {
        }
        try {
            return OffsetDateTime.parse(trimmed).toInstant();
        } catch (DateTimeParseException ignored) {
        }
        try {
            return LocalDateTime.parse(trimmed).atZone(DEFAULT_ZONE).toInstant();
        } catch (DateTimeParseException ex) {
            throw new IOException("Formato de data/hora inválido: " + trimmed, ex);
        }
    }
}