package com.digicheese.digi_v2.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class SecurityIntegrationTest {

    private static final String ADMIN_EMAIL = "admin@example.com";
    private static final String ADMIN_PASSWORD = "Dummy-Admin-1";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void theAdminCreatedFromTheEnvironmentCanLogInAndOut() throws Exception {
        String token = token(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(get("/roles").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));

        mockMvc.perform(post("/auth/logout").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/roles").header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isUnauthorized());
    }

    @Test
    void refusesWrongCredentialsAndForgedTokens() throws Exception {
        login(ADMIN_EMAIL, "Wrong-Password-1")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Identifiants invalides"));
        mockMvc.perform(get("/roles").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returns409ForAnEmailAlreadyUsed() throws Exception {
        String token = token(ADMIN_EMAIL, ADMIN_PASSWORD);

        createUser(token, ADMIN_EMAIL, "Secret-1")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("L'email admin@example.com est déjà utilisé"));
    }

    @Test
    void acceptsTheSamePasswordSpacesAtCreationAndUpdate() throws Exception {
        String token = token(ADMIN_EMAIL, ADMIN_PASSWORD);
        String created = createUser(token, "spaces@example.com", " Created-1 ")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        login("spaces@example.com", " Created-1 ").andExpect(status().isOk());

        mockMvc.perform(patch("/utilisateurs/" + JsonPath.read(created, "$.id"))
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\": \" Updated-1 \"}"))
                .andExpect(status().isOk());

        login("spaces@example.com", " Updated-1 ").andExpect(status().isOk());
        login("spaces@example.com", "Updated-1").andExpect(status().isUnauthorized());
    }

    @Test
    void returnsTheProfileOfTheLoggedInUserOnly() throws Exception {
        mockMvc.perform(get("/auth/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, token("ADMIN@Example.com", ADMIN_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(ADMIN_EMAIL))
                .andExpect(jsonPath("$.roles[0]").value("ADMIN"));
    }

    @Test
    void aDisabledAccountLosesItsAccessAtOnce() throws Exception {
        String admin = token(ADMIN_EMAIL, ADMIN_PASSWORD);
        String created = createUser(admin, "Paul@Example.com", "Secret-1")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("paul@example.com"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String address = "/utilisateurs/" + JsonPath.read(created, "$.id");
        String paul = token("paul@example.com", "Secret-1");
        mockMvc.perform(get("/stocks").header(HttpHeaders.AUTHORIZATION, paul)).andExpect(status().isOk());
        mockMvc.perform(get("/utilisateurs").header(HttpHeaders.AUTHORIZATION, paul))
                .andExpect(status().isForbidden());

        setActive(admin, address, false).andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(get("/stocks").header(HttpHeaders.AUTHORIZATION, paul)).andExpect(status().isUnauthorized());
        login("paul@example.com", "Secret-1")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Identifiants invalides"));

        setActive(admin, address, true).andExpect(jsonPath("$.active").value(true));
        login("paul@example.com", "Secret-1").andExpect(status().isOk());
        mockMvc.perform(get("/stocks").header(HttpHeaders.AUTHORIZATION, paul)).andExpect(status().isUnauthorized());
    }

    @Test
    void changingAPasswordEndsTheOpenSessions() throws Exception {
        String admin = token(ADMIN_EMAIL, ADMIN_PASSWORD);
        String created = createUser(admin, "lea@example.com", "Secret-1")
                .andReturn()
                .getResponse()
                .getContentAsString();
        String lea = token("lea@example.com", "Secret-1");

        mockMvc.perform(patch("/utilisateurs/" + JsonPath.read(created, "$.id"))
                        .header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\": \"Secret-2\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/stocks").header(HttpHeaders.AUTHORIZATION, lea)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/stocks").header(HttpHeaders.AUTHORIZATION, token("lea@example.com", "Secret-2")))
                .andExpect(status().isOk());
    }

    @Test
    void refusesAnEmailOnlyDifferingByCase() throws Exception {
        createUser(token(ADMIN_EMAIL, ADMIN_PASSWORD), "ADMIN@example.com", "Secret-1")
                .andExpect(status().isConflict());
    }

    @Test
    void refusesToDisableTheLastAdmin() throws Exception {
        String admin = token(ADMIN_EMAIL, ADMIN_PASSWORD);
        String profile = mockMvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, admin))
                .andReturn()
                .getResponse()
                .getContentAsString();

        setActive(admin, "/utilisateurs/" + JsonPath.read(profile, "$.id"), false)
                .andExpect(status().isConflict());
    }

    private ResultActions setActive(String token, String address, boolean active) throws Exception {
        return mockMvc.perform(patch(address)
                .header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\": " + active + "}"));
    }

    @Test
    void protectsSystemRoles() throws Exception {
        String token = token(ADMIN_EMAIL, ADMIN_PASSWORD);
        String role = mockMvc.perform(get("/roles/par-libelle")
                        .param("roleLabel", "OP_COLIS")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String address = "/roles/" + JsonPath.read(role, "$.id");

        mockMvc.perform(delete(address).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isConflict());
        mockMvc.perform(patch(address)
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleLabel\": \"AUTRE\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void hidesTheApiDocumentationOutsideDev() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/v3/api-docs").header(HttpHeaders.AUTHORIZATION, token(ADMIN_EMAIL, ADMIN_PASSWORD)))
                .andExpect(status().isNotFound());
    }

    private String token(String email, String password) throws Exception {
        String response = login(email, password)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return "Bearer " + JsonPath.read(response, "$.token");
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"%s\", \"password\": \"%s\"}".formatted(email, password)));
    }

    private ResultActions createUser(String token, String email, String password) throws Exception {
        return mockMvc.perform(post("/utilisateurs")
                .header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"firstname": "New", "lastname": "User", "email": "%s", "password": "%s", "roles": ["OP_COLIS"]}
                        """.formatted(email, password)));
    }
}
