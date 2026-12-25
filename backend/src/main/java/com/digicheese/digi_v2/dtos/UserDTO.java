package com.digicheese.digi_v2.dtos;

import java.util.List;

public record UserDTO(
        Integer id, String firstname, String lastname, String email, boolean active, List<String> roles) {}
