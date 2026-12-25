package com.digicheese.digi_v2.dtos;

import com.digicheese.digi_v2.models.Civility;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CustomerInputDTO(
        Civility civility,

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100, message = "Le nom ne peut pas dépasser 100 caractères")
        String lastname,

        @NotBlank(message = "Le prénom est obligatoire")
        @Size(max = 100, message = "Le prénom ne peut pas dépasser 100 caractères")
        String firstname,

        @Email(message = "L'email est mal formé")
        @Size(max = 255, message = "L'email ne peut pas dépasser 255 caractères")
        String email,

        @Pattern(regexp = "\\+?[0-9 .()-]{6,19}", message = "Le téléphone est mal formé")
        String phone,

        @NotEmpty(message = "Au moins une adresse est obligatoire")
        List<@NotNull(message = "L'adresse est obligatoire") @Valid AddressInputDTO> addresses) {

    public CustomerInputDTO {
        lastname = lastname == null ? null : lastname.trim();
        firstname = firstname == null ? null : firstname.trim();
        email = emptyToNull(email);
        phone = emptyToNull(phone);
    }

    static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
