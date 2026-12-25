package com.digicheese.digi_v2;

import java.io.IOException;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

public final class TestData {

    private static final JsonMapper JSON_MAPPER = JsonMapper.shared();

    private TestData() {}

    // Request DTOs holding a password have no setter: build them as the API does, from JSON.
    public static <T> T fromJson(Class<T> type, String json) {
        return JSON_MAPPER.readValue(json, type);
    }

    // The identifiers are given by the database, entities have no setter for them
    public static <T> T withId(T entity, int id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }

    public static String firstPageOf(byte[] pdf) throws IOException {
        try (PdfReader reader = new PdfReader(pdf)) {
            return new PdfTextExtractor(reader).getTextFromPage(1);
        }
    }
}
