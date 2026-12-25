package com.digicheese.digi_v2.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

public class UserUpdateDTO {

    @Size(max = 100, message = "Le prénom ne peut pas dépasser 100 caractères")
    private String firstname;

    @Size(max = 100, message = "Le nom ne peut pas dépasser 100 caractères")
    private String lastname;

    @Email(message = "L'email est mal formé")
    @Size(max = 255, message = "L'email ne peut pas dépasser 255 caractères")
    private String email;

    @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractères")
    @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).+$",
            message = "Le mot de passe doit contenir une minuscule, une majuscule, un chiffre et un caractère spécial")
    @MaxUtf8Bytes(
            value = 72,
            message = "Le mot de passe ne peut pas dépasser 72 octets (un caractère accentué en compte 2 ou plus)")
    private String password;

    @Size(min = 1, message = "Au moins un rôle est obligatoire")
    private Set<@NotNull(message = "Le rôle est obligatoire") String> roles;

    private Boolean active;

    public String getFirstname() {
        return firstname;
    }

    public String getLastname() {
        return lastname;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public Set<String> getRoles() {
        return roles;
    }

    public Boolean getActive() {
        return active;
    }
}
