package com.digicheese.digi_v2;

import tools.jackson.databind.json.JsonMapper;

public final class TestDtos {

    private static final JsonMapper JSON_MAPPER = JsonMapper.shared();

    private TestDtos() {}

    // Request DTOs have no setter: build them as the API does, from JSON.
    public static <T> T fromJson(Class<T> type, String json) {
        return JSON_MAPPER.readValue(json, type);
    }
}
