package com.digicheese.digi_v2.dtos;

import com.digicheese.digi_v2.models.Civility;

public record CustomerSummaryDTO(
        Integer id, Civility civility, String lastname, String firstname, String email, String phone) {}
