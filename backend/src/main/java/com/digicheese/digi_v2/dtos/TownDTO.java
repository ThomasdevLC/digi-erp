package com.digicheese.digi_v2.dtos;

import java.time.Instant;

public record TownDTO(Integer id, String name, String postalCode, String updatedBy, Instant updatedAt) {}
