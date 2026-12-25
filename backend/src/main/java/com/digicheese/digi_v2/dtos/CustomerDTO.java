package com.digicheese.digi_v2.dtos;

import com.digicheese.digi_v2.models.Civility;
import java.time.Instant;
import java.util.List;

public record CustomerDTO(
        Integer id,
        Civility civility,
        String lastname,
        String firstname,
        String email,
        String phone,
        List<AddressDTO> addresses,
        String updatedBy,
        Instant updatedAt) {}
