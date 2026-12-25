package com.digicheese.digi_v2.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.ApiTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class SecurityIntegrationTest extends ApiTest {

    private static final String ADMIN_EMAIL = "admin@example.com";
    private static final String ADMIN_PASSWORD = "Dummy-Admin-1";

    @Test
    void theAdminCreatedFromTheEnvironmentCanLogInAndOut() throws Exception {
        String token = token(ADMIN_EMAIL, ADMIN_PASSWORD);

        sendAs(token, HttpMethod.GET, "/roles", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));

        sendAs(token, HttpMethod.POST, "/auth/logout", "").andExpect(status().isNoContent());
        sendAs(token, HttpMethod.GET, "/roles", "").andExpect(status().isUnauthorized());
    }

    @Test
    void refusesWrongCredentialsAndForgedTokens() throws Exception {
        login(ADMIN_EMAIL, "Wrong-Password-1")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Identifiants invalides"));
        sendAs("Bearer not-a-token", HttpMethod.GET, "/roles", "").andExpect(status().isUnauthorized());
    }

    @Test
    void returns409ForAnEmailAlreadyUsedWhateverItsCase() throws Exception {
        String token = token(ADMIN_EMAIL, ADMIN_PASSWORD);

        createUser(token, "ADMIN@example.com", "Secret-1")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("L'email admin@example.com est déjà utilisé"));
    }

    @Test
    void acceptsTheSamePasswordSpacesAtCreationAndUpdate() throws Exception {
        String token = token(ADMIN_EMAIL, ADMIN_PASSWORD);
        int id = idOf(createUser(token, "spaces@example.com", " Created-1 ").andExpect(status().isCreated()));
        login("spaces@example.com", " Created-1 ").andExpect(status().isOk());

        sendAs(token, HttpMethod.PATCH, "/utilisateurs/" + id, "{\"password\": \" Updated-1 \"}")
                .andExpect(status().isOk());

        login("spaces@example.com", " Updated-1 ").andExpect(status().isOk());
        login("spaces@example.com", "Updated-1").andExpect(status().isUnauthorized());
    }

    @Test
    void returnsTheProfileOfTheLoggedInUserOnly() throws Exception {
        perform(get("/auth/me")).andExpect(status().isUnauthorized());
        sendAs(token("ADMIN@Example.com", ADMIN_PASSWORD), HttpMethod.GET, "/auth/me", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(ADMIN_EMAIL))
                .andExpect(jsonPath("$.roles[0]").value("ADMIN"));
    }

    @Test
    void aDisabledAccountLosesItsAccessAtOnce() throws Exception {
        String admin = token(ADMIN_EMAIL, ADMIN_PASSWORD);
        int id = idOf(createUser(admin, "Paul@Example.com", "Secret-1")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("paul@example.com")));
        String address = "/utilisateurs/" + id;
        String paul = token("paul@example.com", "Secret-1");
        sendAs(paul, HttpMethod.GET, "/stocks", "").andExpect(status().isOk());
        sendAs(paul, HttpMethod.GET, "/utilisateurs", "").andExpect(status().isForbidden());

        setActive(admin, address, false).andExpect(jsonPath("$.active").value(false));

        sendAs(paul, HttpMethod.GET, "/stocks", "").andExpect(status().isUnauthorized());
        login("paul@example.com", "Secret-1")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Identifiants invalides"));

        setActive(admin, address, true).andExpect(jsonPath("$.active").value(true));
        login("paul@example.com", "Secret-1").andExpect(status().isOk());
        sendAs(paul, HttpMethod.GET, "/stocks", "").andExpect(status().isUnauthorized());
    }

    @Test
    void changingAPasswordEndsTheOpenSessions() throws Exception {
        String admin = token(ADMIN_EMAIL, ADMIN_PASSWORD);
        int id = idOf(createUser(admin, "lea@example.com", "Secret-1"));
        String lea = token("lea@example.com", "Secret-1");

        sendAs(admin, HttpMethod.PATCH, "/utilisateurs/" + id, "{\"password\": \"Secret-2\"}")
                .andExpect(status().isOk());

        sendAs(lea, HttpMethod.GET, "/stocks", "").andExpect(status().isUnauthorized());
        sendAs(token("lea@example.com", "Secret-2"), HttpMethod.GET, "/stocks", "")
                .andExpect(status().isOk());
    }

    @Test
    void protectsSystemRoles() throws Exception {
        String token = token(ADMIN_EMAIL, ADMIN_PASSWORD);
        int id = idOf(sendAs(token, HttpMethod.GET, "/roles/par-libelle?roleLabel=OP_COLIS", ""));
        String address = "/roles/" + id;

        sendAs(token, HttpMethod.DELETE, address, "").andExpect(status().isConflict());
        sendAs(token, HttpMethod.PATCH, address, "{\"roleLabel\": \"AUTRE\"}").andExpect(status().isConflict());
    }

    @Test
    void hidesTheApiDocumentationOutsideDev() throws Exception {
        perform(get("/v3/api-docs")).andExpect(status().isUnauthorized());
        sendAs(token(ADMIN_EMAIL, ADMIN_PASSWORD), HttpMethod.GET, "/v3/api-docs", "")
                .andExpect(status().isNotFound());
    }

    private String token(String email, String password) throws Exception {
        String response = content(login(email, password).andExpect(status().isOk()));
        return "Bearer " + JsonPath.read(response, "$.token");
    }

    private ResultActions login(String email, String password) throws Exception {
        return send(
                HttpMethod.POST, "/auth/login", "{\"email\": \"%s\", \"password\": \"%s\"}".formatted(email, password));
    }

    private ResultActions createUser(String token, String email, String password) throws Exception {
        return sendAs(token, HttpMethod.POST, "/utilisateurs", """
                        {"firstname": "New", "lastname": "User", "email": "%s", "password": "%s", "roles": ["OP_COLIS"]}
                        """.formatted(email, password));
    }

    private ResultActions setActive(String token, String address, boolean active) throws Exception {
        return sendAs(token, HttpMethod.PATCH, address, "{\"active\": " + active + "}");
    }

    private ResultActions sendAs(String token, HttpMethod method, String path, String body) throws Exception {
        return perform(request(method, path)
                .header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}
