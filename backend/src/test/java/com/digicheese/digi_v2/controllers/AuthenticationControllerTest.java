package com.digicheese.digi_v2.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.LoginResponseDTO;
import com.digicheese.digi_v2.services.IAuthenticationService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(AuthenticationController.class)
class AuthenticationControllerTest extends ControllerTest {

    private static final String CREDENTIALS = "{\"email\": \"john@example.com\", \"password\": \"Secret-1\"}";

    @MockitoBean
    private IAuthenticationService authenticationService;

    @Test
    void returnsATokenAtLogin() throws Exception {
        when(authenticationService.login(any())).thenReturn(new LoginResponseDTO("token", 3600));

        mockMvc()
                .perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREDENTIALS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token"))
                .andExpect(jsonPath("$.expiresIn").value(3600));
    }

    @Test
    void returns401ForWrongCredentials() throws Exception {
        when(authenticationService.login(any())).thenThrow(new BadCredentialsException("wrong"));

        mockMvc()
                .perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREDENTIALS))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Identifiants invalides"));
    }

    @Test
    void logsOutWithTheTokenOfTheRequest() throws Exception {
        mockMvc()
                .perform(post("/auth/logout").header("Authorization", "Bearer token"))
                .andExpect(status().isNoContent());

        verify(authenticationService).logout("Bearer token");
    }
}
