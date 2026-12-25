package com.digicheese.digi_v2.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.UserDTO;
import com.digicheese.digi_v2.exceptions.DuplicateResourceException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.services.IUserService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(UserController.class)
class UserControllerTest extends ControllerTest {

    private static final UserDTO JOHN = new UserDTO(1, "John", "Red", "john@example.com", true, List.of("OP_COLIS"));
    private static final String VALID_USER = """
            {"firstname": "John", "lastname": "Red", "email": "john@example.com", "password": "Secret-1",
             "roles": ["OP_COLIS"]}
            """;

    @MockitoBean
    private IUserService userService;

    @Test
    void requiresAuthentication() throws Exception {
        mockMvc()
                .perform(get("/utilisateurs"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentification requise"));
    }

    @Test
    @WithMockUser(roles = "OP_COLIS")
    void isRestrictedToAdministrators() throws Exception {
        mockMvc().perform(get("/utilisateurs")).andExpect(status().isForbidden());
        mockMvc().perform(get("/utilisateurs/1")).andExpect(status().isForbidden());
        mockMvc()
                .perform(post("/utilisateurs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_USER))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Accès refusé"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void listsUsersWithTheirStatusAndRoles() throws Exception {
        when(userService.getAllUsers()).thenReturn(List.of(JOHN));

        mockMvc()
                .perform(get("/utilisateurs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].active").value(true))
                .andExpect(jsonPath("$[0].roles[0]").value("OP_COLIS"))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @ParameterizedTest
    @CsvSource({"72, 200", "73, 400"})
    @WithMockUser(roles = "ADMIN")
    void limitsPasswordsTo72Bytes(int bytes, int expectedStatus) throws Exception {
        // "é" takes 2 bytes in UTF-8
        String password = "Aa1-" + "é".repeat(34) + "x".repeat(bytes - 72);

        mockMvc()
                .perform(patch("/utilisateurs/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\": \"" + password + "\"}"))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void requiresAtLeastOneRole() throws Exception {
        mockMvc()
                .perform(post("/utilisateurs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_USER.replace("\"OP_COLIS\"", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.roles").value("Au moins un rôle est obligatoire"));
        mockMvc()
                .perform(patch("/utilisateurs/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\": []}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.roles").value("Au moins un rôle est obligatoire"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void refusesAnEmptyRoleAndATooLongEmail() throws Exception {
        String email = "a@" + (("b".repeat(60) + ".").repeat(4)) + "example.com";
        String body = "{\"email\": \"" + email + "\", \"roles\": [null]}";
        for (HttpMethod method : List.of(HttpMethod.POST, HttpMethod.PATCH)) {
            mockMvc()
                    .perform(request(method, method == HttpMethod.POST ? "/utilisateurs" : "/utilisateurs/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors['roles[]']").value("Le rôle est obligatoire"))
                    .andExpect(jsonPath("$.fieldErrors.email").value("L'email ne peut pas dépasser 255 caractères"));
        }
        verifyNoInteractions(userService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createsAUser() throws Exception {
        when(userService.createUser(any())).thenReturn(JOHN);

        mockMvc()
                .perform(post("/utilisateurs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_USER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void returns400WithTheInvalidFields() throws Exception {
        mockMvc()
                .perform(post("/utilisateurs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"not-an-email\", \"password\": \"Secret-1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstname").value("Le prénom est obligatoire"))
                .andExpect(jsonPath("$.fieldErrors.email").value("L'email est mal formé"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void returns409WhenTheEmailIsTaken() throws Exception {
        when(userService.createUser(any())).thenThrow(new DuplicateResourceException("L'email est déjà utilisé"));

        mockMvc()
                .perform(post("/utilisateurs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_USER))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("L'email est déjà utilisé"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void returns409WhenTwoCreationsCompete() throws Exception {
        when(userService.createUser(any()))
                .thenThrow(new DataIntegrityViolationException("uk6dotkott2kjsp8vw4d0m25fb7"));

        mockMvc()
                .perform(post("/utilisateurs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_USER))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Opération impossible : elle est en conflit avec des données existantes"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void returns405ForAnUnsupportedMethod() throws Exception {
        mockMvc()
                .perform(put("/utilisateurs/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_USER))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.message").value("Méthode PUT non supportée pour cette adresse"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void returns415ForAnUnsupportedContentType() throws Exception {
        mockMvc()
                .perform(post("/utilisateurs").contentType(MediaType.TEXT_PLAIN).content(VALID_USER))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.message").value("Type de contenu non supporté, utilisez application/json"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void returns404WithAPreciseMessage() throws Exception {
        when(userService.getById(9)).thenThrow(new ResourceNotFoundException("Aucun utilisateur avec l'identifiant 9"));

        mockMvc()
                .perform(get("/utilisateurs/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Aucun utilisateur avec l'identifiant 9"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void readsUpdatesAndDeletesAUser() throws Exception {
        when(userService.getByEmail("john@example.com")).thenReturn(JOHN);
        when(userService.updateUser(any(), any())).thenReturn(JOHN);

        mockMvc()
                .perform(get("/utilisateurs/par-email").param("email", "john@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        mockMvc()
                .perform(patch("/utilisateurs/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstname\": \"John\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstname").value("John"));
        mockMvc().perform(delete("/utilisateurs/1")).andExpect(status().isNoContent());
    }
}
