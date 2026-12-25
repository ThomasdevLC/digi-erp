package com.digicheese.digi_v2.controllers;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.PackagingChoiceDTO;
import com.digicheese.digi_v2.services.IOrderPackagingService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(OrderPackagingController.class)
@WithMockUser(roles = "OP_COLIS")
class OrderPackagingControllerTest extends ControllerTest {

    private static final String PATH = "/commandes/3/conditionnement";

    @MockitoBean
    private IOrderPackagingService orderPackagingService;

    @Test
    void keepsOnlyTheChosenPackagingOfTheRequest() throws Exception {
        send(HttpMethod.POST, PATH, "{\"packagingId\": 2, \"shippingCents\": 1, \"totalWeightGrams\": 1}")
                .andExpect(status().isOk());

        verify(orderPackagingService).validate(3, new PackagingChoiceDTO(2));
    }

    @Test
    void requiresAPackaging() throws Exception {
        send(HttpMethod.POST, PATH, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.packagingId").value("L'emballage est obligatoire"));
        verifyNoInteractions(orderPackagingService);
    }

    @Test
    void isOpenToAdministratorsAndParcelOperatorsOnly() throws Exception {
        mockMvc().perform(get(PATH).with(user("anna").roles("OP_COLIS"))).andExpect(status().isOk());
        mockMvc().perform(get(PATH).with(user("john").roles("ADMIN"))).andExpect(status().isOk());
        mockMvc().perform(get(PATH).with(user("mike").roles("OP_STOCK"))).andExpect(status().isForbidden());
        mockMvc()
                .perform(post(PATH)
                        .with(user("mike").roles("OP_STOCK"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"packagingId\": 2}"))
                .andExpect(status().isForbidden());
    }

    private ResultActions send(HttpMethod method, String path, String body) throws Exception {
        return mockMvc()
                .perform(request(method, path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }
}
