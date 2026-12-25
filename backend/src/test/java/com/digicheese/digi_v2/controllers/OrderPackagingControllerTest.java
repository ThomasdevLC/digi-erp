package com.digicheese.digi_v2.controllers;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.PackagingChoiceDTO;
import com.digicheese.digi_v2.services.IOrderPackagingService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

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
}
