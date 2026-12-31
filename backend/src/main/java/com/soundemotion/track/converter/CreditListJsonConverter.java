package com.soundemotion.track.converter;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.soundemotion.track.Credit;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.io.IOException;
import java.util.List;

@Converter
public class CreditListJsonConverter implements AttributeConverter<List<Credit>, String> {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<Credit>> TYPE = new TypeReference<>() {
    };

    @Override
    public String convertToDatabaseColumn(List<Credit> attribute) {
        try {
            return MAPPER.writeValueAsString(attribute == null ? List.of() : attribute);
        } catch (IOException e) {
            throw new IllegalArgumentException("Unable to serialize credits", e);
        }
    }

    @Override
    public List<Credit> convertToEntityAttribute(String dbData) {
        try {
            return dbData == null || dbData.isBlank() ? List.of() : MAPPER.readValue(dbData, TYPE);
        } catch (IOException e) {
            throw new IllegalArgumentException("Unable to deserialize credits", e);
        }
    }
}
