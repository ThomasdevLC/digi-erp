package com.digicheese.digi_v2.config;

import com.digicheese.digi_v2.models.CommunicationType;
import java.util.Arrays;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

// An unknown type is answered with a 400
@Component
public class CommunicationTypeConverter implements Converter<String, CommunicationType> {

    @Override
    public CommunicationType convert(String path) {
        return Arrays.stream(CommunicationType.values())
                .filter(type -> type.getPath().equals(path))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Type de communication inconnu"));
    }
}
