package com.digicheese.digi_v2.controllers;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.OrderCreateDTO;
import com.digicheese.digi_v2.dtos.OrderLineInputDTO;
import com.digicheese.digi_v2.services.IOrderService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(OrderController.class)
@WithMockUser(roles = "OP_COLIS")
class OrderControllerTest extends ControllerTest {

    private static final String ORDER = """
            {"customerId": 1, "addressId": 2, "lines": [{"itemId": 3, "quantity": 1}]}
            """;

    @MockitoBean
    private IOrderService orderService;

    @Test
    void createsAnOrderIgnoringTotalsAndStatusEnteredByTheUser() throws Exception {
        send(HttpMethod.POST, "/commandes", ORDER.replaceFirst("\\{", "{\"status\": \"DONE\", \"totalPoints\": 1,"))
                .andExpect(status().isCreated());

        verify(orderService).create(new OrderCreateDTO(1, 2, null, List.of(new OrderLineInputDTO(3, 1))));
    }

    @Test
    void namesTheMissingFields() throws Exception {
        send(HttpMethod.POST, "/commandes", "{\"lines\": []}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.customerId").value("Le client est obligatoire"))
                .andExpect(jsonPath("$.fieldErrors.addressId").value("L'adresse de livraison est obligatoire"))
                .andExpect(jsonPath("$.fieldErrors.lines").value("Au moins un article est obligatoire"));
        send(HttpMethod.POST, "/commandes", ORDER.replace("\"itemId\": 3, \"quantity\": 1", "\"quantity\": 0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['lines[0].itemId']").value("L'article est obligatoire"))
                .andExpect(jsonPath("$.fieldErrors['lines[0].quantity']")
                        .value("La quantité doit être supérieure à zéro"));
        send(HttpMethod.POST, "/commandes", ORDER.replace("\"quantity\": 1", "\"quantity\": 1.5"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(orderService);
    }

    @Test
    void refusesAnEmptyTrackingNumberAlone() throws Exception {
        send(HttpMethod.PUT, "/commandes/1/suivi", "{\"trackingNumber\": \" \"}")
                .andExpect(status().isBadRequest());
        send(HttpMethod.POST, "/commandes/1/expedition", "{}").andExpect(status().isOk());
    }

    @Test
    void offersNeitherDeletionNorFreeStatusChange() throws Exception {
        send(HttpMethod.DELETE, "/commandes/1", "").andExpect(status().isMethodNotAllowed());
        send(HttpMethod.PATCH, "/commandes/1", "{\"status\": \"ONGOING\"}").andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(orderService);
    }

    @Test
    void isClosedToStockOperators() throws Exception {
        for (String path : new String[] {"/commandes", "/commandes/1", "/commandes/1/historique"}) {
            mockMvc().perform(get(path).with(user("mike").roles("OP_STOCK"))).andExpect(status().isForbidden());
            mockMvc().perform(get(path).with(user("john").roles("ADMIN"))).andExpect(status().isOk());
        }
        checkForbidden(HttpMethod.POST, "/commandes", ORDER);
        checkForbidden(HttpMethod.PUT, "/commandes/1", ORDER);
        checkForbidden(HttpMethod.POST, "/commandes/1/expedition", "{}");
        checkForbidden(HttpMethod.PUT, "/commandes/1/suivi", "{\"trackingNumber\": \"A\"}");
    }

    private void checkForbidden(HttpMethod method, String path, String body) throws Exception {
        mockMvc()
                .perform(request(method, path)
                        .with(user("mike").roles("OP_STOCK"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    private ResultActions send(HttpMethod method, String path, String body) throws Exception {
        return mockMvc()
                .perform(request(method, path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }
}
