package com.soundemotion.track.converter;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.io.IOException;
import java.util.List;

@Converter
public class DoubleListJsonConverter implements AttributeConverter<List<Double>, String> {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<Double>> TYPE = new TypeReference<>() {
    };

    @Override
    public String convertToDatabaseColumn(List<Double> attribute) {
        try {
            return MAPPER.writeValueAsString(attribute);
        } catch (IOException e) {
            throw new IllegalArgumentException("Unable to serialize waveform peaks", e);
        }
    }

    @Override
    public List<Double> convertToEntityAttribute(String dbData) {
        try {
            return dbData == null || dbData.isBlank() ? null : MAPPER.readValue(dbData, TYPE);
        } catch (IOException e) {
            throw new IllegalArgumentException("Unable to deserialize waveform peaks", e);
        }
    }
}
