package com.digicheese.digi_v2.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.ItemDTO;
import com.digicheese.digi_v2.dtos.ItemInputDTO;
import com.digicheese.digi_v2.services.IItemService;
import com.digicheese.digi_v2.services.IPackagingService;
import com.digicheese.digi_v2.services.ISettingService;
import com.digicheese.digi_v2.services.IShippingFeeService;
import com.digicheese.digi_v2.services.ITownService;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest({
    ItemController.class,
    PackagingController.class,
    TownController.class,
    ShippingFeeController.class,
    SettingController.class
})
@MockitoBean(types = {IPackagingService.class, IShippingFeeService.class})
@WithMockUser(roles = "ADMIN")
class ReferenceControllersTest extends ControllerTest {

    private static final String ITEM = """
            {"name": "Tasse", "weightGrams": 320, "lengthMm": 110, "widthMm": 90, "heightMm": 95,
             "points": 40, "valueCents": 1290}
            """;

    @MockitoBean
    private IItemService itemService;

    @MockitoBean
    private ITownService townService;

    @MockitoBean
    private ISettingService settingService;

    @Test
    void createsAnItem() throws Exception {
        when(itemService.create(any()))
                .thenReturn(new ItemDTO(1, "Tasse", 320, 110, 90, 95, 940_500, 40, 1290, "john", Instant.EPOCH));

        send(HttpMethod.POST, "/articles", ITEM)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.volumeMm3").value(940_500))
                .andExpect(jsonPath("$.valueCents").value(1290))
                .andExpect(jsonPath("$.updatedBy").value("john"));
    }

    @Test
    void ignoresAVolumeEnteredByTheUser() throws Exception {
        send(HttpMethod.POST, "/articles", ITEM.replace("{", "{\"volumeMm3\": 1,"))
                .andExpect(status().isCreated());

        verify(itemService).create(new ItemInputDTO("Tasse", 320, 110, 90, 95, 40, 1290));
    }

    @Test
    void refusesInvalidItems() throws Exception {
        send(HttpMethod.POST, "/articles", "{\"name\": \" \", \"weightGrams\": 0, \"valueCents\": -1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").value("Le nom est obligatoire"))
                .andExpect(jsonPath("$.fieldErrors.weightGrams").value("Le poids doit être supérieur à zéro"))
                .andExpect(jsonPath("$.fieldErrors.lengthMm").value("La longueur est obligatoire"))
                .andExpect(jsonPath("$.fieldErrors.valueCents").value("La valeur ne peut pas être négative"));
        verifyNoInteractions(itemService);
    }

    @Test
    void refusesFloatingAmounts() throws Exception {
        send(HttpMethod.POST, "/articles", ITEM.replace("1290", "12.9")).andExpect(status().isBadRequest());
        verifyNoInteractions(itemService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1000", "010000", "2A004", ""})
    void refusesInvalidPostalCodes(String postalCode) throws Exception {
        send(HttpMethod.POST, "/communes", "{\"name\": \"Bourg\", \"postalCode\": \"" + postalCode + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.postalCode").value("Le code postal doit contenir 5 chiffres"));
        verifyNoInteractions(townService);
    }

    @Test
    void neitherCreatesNorDeletesSettings() throws Exception {
        send(HttpMethod.POST, "/parametres", "{\"value\": 1}").andExpect(status().isMethodNotAllowed());
        send(HttpMethod.DELETE, "/parametres/PACKAGING_FILL_RATE", "").andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(settingService);
    }

    @ParameterizedTest
    @CsvSource({
        "/articles, OP_COLIS, 200",
        "/articles, OP_STOCK, 200",
        "/emballages, OP_COLIS, 200",
        "/emballages, OP_STOCK, 403",
        "/communes, OP_COLIS, 200",
        "/communes, OP_STOCK, 403",
        "/frais-envoi, OP_COLIS, 200",
        "/frais-envoi, OP_STOCK, 403",
        "/parametres, OP_COLIS, 403",
        "/parametres, OP_STOCK, 403"
    })
    void restrictsReadingsByRole(String path, String role, int expectedStatus) throws Exception {
        mockMvc().perform(get(path).with(user("user").roles(role))).andExpect(status().is(expectedStatus));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/articles", "/emballages", "/communes", "/frais-envoi"})
    void onlyAdministratorsWrite(String path) throws Exception {
        String body = switch (path) {
            case "/articles" -> ITEM;
            case "/emballages" -> """
                    {"name": "A", "weightGrams": 1, "lengthMm": 1, "widthMm": 1, "heightMm": 1}
                    """;
            case "/communes" -> "{\"name\": \"A\", \"postalCode\": \"01000\"}";
            default -> "{\"label\": \"A\", \"maxWeightGrams\": 1, \"priceCents\": 0}";
        };
        for (String role : new String[] {"OP_COLIS", "OP_STOCK"}) {
            for (HttpMethod method : new HttpMethod[] {HttpMethod.POST, HttpMethod.PUT, HttpMethod.DELETE}) {
                String target = method == HttpMethod.POST ? path : path + "/1";
                mockMvc()
                        .perform(request(method, target)
                                .with(user("user").roles(role))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                        .andExpect(status().isForbidden());
            }
        }
        send(HttpMethod.POST, path, body).andExpect(status().isCreated());
        send(HttpMethod.PUT, path + "/1", body).andExpect(status().isOk());
        send(HttpMethod.DELETE, path + "/1", "").andExpect(status().isNoContent());
    }

    private ResultActions send(HttpMethod method, String path, String body) throws Exception {
        return mockMvc()
                .perform(request(method, path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }
}
