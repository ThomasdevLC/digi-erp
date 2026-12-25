package com.digicheese.digi_v2.controllers;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.services.ICustomerService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(CustomerController.class)
@WithMockUser(roles = "OP_COLIS")
class CustomerControllerTest extends ControllerTest {

    private static final String CUSTOMER = """
            {"lastname": "Durand", "firstname": "Alix",
             "addresses": [{"streetNumber": "1", "streetName": "rue A", "townId": 7}]}
            """;

    @MockitoBean
    private ICustomerService customerService;

    @Test
    void createsACustomerWithOnlyTheMandatoryFields() throws Exception {
        send(HttpMethod.POST, "/clients", CUSTOMER).andExpect(status().isCreated());
    }

    @Test
    void refusesACustomerWithoutAddress() throws Exception {
        send(HttpMethod.POST, "/clients", "{\"lastname\": \"Durand\", \"firstname\": \"Alix\", \"addresses\": []}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.addresses").value("Au moins une adresse est obligatoire"));
        verifyNoInteractions(customerService);
    }

    @Test
    void refusesAMissingAddressInTheList() throws Exception {
        send(HttpMethod.POST, "/clients", "{\"lastname\": \"Durand\", \"firstname\": \"Alix\", \"addresses\": [null]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['addresses[0]']").value("L'adresse est obligatoire"));
    }

    @Test
    void refusesInvalidFields() throws Exception {
        send(HttpMethod.POST, "/clients", """
                {"lastname": "", "email": "abc", "phone": "call me", "addresses": [{"streetNumber": "1"}]}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.lastname").value("Le nom est obligatoire"))
                .andExpect(jsonPath("$.fieldErrors.firstname").value("Le prénom est obligatoire"))
                .andExpect(jsonPath("$.fieldErrors.email").value("L'email est mal formé"))
                .andExpect(jsonPath("$.fieldErrors.phone").value("Le téléphone est mal formé"))
                .andExpect(jsonPath("$.fieldErrors['addresses[0].streetName']").value("La voie est obligatoire"))
                .andExpect(jsonPath("$.fieldErrors['addresses[0].townId']").value("La commune est obligatoire"));
    }

    @Test
    void refusesAnUnknownCivility() throws Exception {
        send(HttpMethod.POST, "/clients", CUSTOMER.replaceFirst("\\{", "{\"civility\": \"LORD\","))
                .andExpect(status().isBadRequest());
    }

    @Test
    void hidesEverythingFromStockOperators() throws Exception {
        for (String path : new String[] {"/clients", "/clients/1", "/clients/1/historique"}) {
            mockMvc().perform(get(path).with(user("mike").roles("OP_STOCK"))).andExpect(status().isForbidden());
            mockMvc().perform(get(path).with(user("john").roles("ADMIN"))).andExpect(status().isOk());
        }
        for (HttpMethod method : new HttpMethod[] {HttpMethod.POST, HttpMethod.PUT, HttpMethod.DELETE}) {
            mockMvc()
                    .perform(request(method, method == HttpMethod.POST ? "/clients" : "/clients/1")
                            .with(user("mike").roles("OP_STOCK"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(CUSTOMER))
                    .andExpect(status().isForbidden());
        }
        verify(customerService, never()).delete(anyInt());
    }

    private ResultActions send(HttpMethod method, String path, String body) throws Exception {
        return mockMvc()
                .perform(request(method, path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }
}
