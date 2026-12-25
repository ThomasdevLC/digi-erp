package com.digicheese.digi_v2.dtos;

import java.time.Instant;

public record SettingDTO(String code, String label, int value, int min, int max, String updatedBy, Instant updatedAt) {}
