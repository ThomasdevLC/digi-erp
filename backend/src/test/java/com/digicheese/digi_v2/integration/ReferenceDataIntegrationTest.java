package com.digicheese.digi_v2.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.repositories.ItemRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import com.digicheese.digi_v2.services.IHistoryService;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
@WithMockUser(username = "admin@example.com", roles = "ADMIN")
class ReferenceDataIntegrationTest {

    private static final String ITEM = """
            {"name": "%s", "weightGrams": 320, "lengthMm": 3000, "widthMm": 2000, "heightMm": 1000,
             "points": 40, "valueCents": 1290}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private IHistoryService historyService;

    @Autowired
    private EntityManager entityManager;

    @Test
    void managesAnItemFromItsCreationToItsDeletion() throws Exception {
        int id = create("/articles", ITEM.formatted("Tasse"));

        mockMvc.perform(get("/stocks").param("name", "tasse"))
                .andExpect(jsonPath("$.content[0].quantity").value(0));
        send(HttpMethod.PUT, "/articles/" + id, ITEM.formatted("Grande tasse"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.volumeMm3").value(6_000_000_000L))
                .andExpect(jsonPath("$.updatedBy").value("admin@example.com"));
        send(HttpMethod.DELETE, "/articles/" + id, "").andExpect(status().isNoContent());
        entityManager.flush();

        assertThat(stockRepository.count()).isZero();
        send(HttpMethod.GET, "/articles/" + id, "").andExpect(status().isNotFound());
        assertThat(historyService.getHistory(HistoryType.ITEM, id))
                .extracting(HistoryEntryDTO::action, HistoryEntryDTO::author, HistoryEntryDTO::detail)
                .containsExactly(
                        tuple(HistoryAction.DELETED, "admin@example.com", "Article Grande tasse"),
                        tuple(
                                HistoryAction.UPDATED,
                                "admin@example.com",
                                "Article Grande tasse. Champs modifiés : nom"),
                        tuple(HistoryAction.CREATED, "admin@example.com", "Article Tasse"));
    }

    @Test
    void refusesANameOnlyDifferingByCase() throws Exception {
        create("/articles", ITEM.formatted("Tasse à café"));

        send(HttpMethod.POST, "/articles", ITEM.formatted("TASSE À CAFÉ"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("L'article TASSE À CAFÉ existe déjà"));
    }

    @Test
    void refusesToDeleteAnItemInStock() throws Exception {
        Item item = itemRepository.save(new Item("Tasse", 1, 1, 1, 1, 0, 0));
        stockRepository.saveAndFlush(new Stock(item, 2));

        send(HttpMethod.DELETE, "/articles/" + item.getId(), "").andExpect(status().isConflict());

        assertThat(itemRepository.existsById(item.getId())).isTrue();
    }

    @Test
    void managesPackagings() throws Exception {
        String box = """
                {"name": "Carton", "lengthMm": 400, "widthMm": 300, "heightMm": 200, "weightGrams": 320}
                """;
        int id = create("/emballages", box);

        send(HttpMethod.POST, "/emballages", box.replace("Carton", "carton")).andExpect(status().isConflict());
        send(HttpMethod.PUT, "/emballages/" + id, box.replace("320", "350"))
                .andExpect(jsonPath("$.weightGrams").value(350))
                .andExpect(jsonPath("$.volumeMm3").value(24_000_000));
        send(HttpMethod.DELETE, "/emballages/" + id, "").andExpect(status().isNoContent());
    }

    @Test
    void searchesTownsByTheBeginningOfTheirNameOrPostalCode() throws Exception {
        create("/communes", town("Bourg-en-Bresse", "01000"));
        create("/communes", town("Nantes", "44000"));
        create("/communes", town("Nantes", "44100"));

        send(HttpMethod.POST, "/communes", town("NANTES", "44000")).andExpect(status().isConflict());
        mockMvc.perform(get("/communes").param("search", "nan"))
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get("/communes").param("search", "010"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].postalCode").value("01000"));
        mockMvc.perform(get("/communes").param("search", "antes"))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @ParameterizedTest
    @CsvSource({"1, 495", "250, 495", "251, 790", "1000, 790"})
    void findsTheFirstFeeCoveringAWeight(int weight, int price) throws Exception {
        create("/frais-envoi", fee("1 kg", 1000, 790));
        create("/frais-envoi", fee("250 g", 250, 495));

        mockMvc.perform(get("/frais-envoi/applicable").param("weightGrams", String.valueOf(weight)))
                .andExpect(jsonPath("$.priceCents").value(price));
        mockMvc.perform(get("/frais-envoi/applicable").param("weightGrams", "1001"))
                .andExpect(status().isUnprocessableContent());
        send(HttpMethod.POST, "/frais-envoi", fee("Autre", 250, 1)).andExpect(status().isConflict());
    }

    @Test
    void changesTheFillRateCreatedByTheMigration() throws Exception {
        mockMvc.perform(get("/parametres"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].code").value("PACKAGING_FILL_RATE"))
                .andExpect(jsonPath("$[0].value").value(85))
                .andExpect(jsonPath("$[1].code").value("STOCK_ALERT_THRESHOLD"))
                .andExpect(jsonPath("$[1].value").value(10));
        send(HttpMethod.PUT, "/parametres/STOCK_ALERT_THRESHOLD", "{\"value\": -1}")
                .andExpect(status().isUnprocessableContent());

        send(HttpMethod.PUT, "/parametres/PACKAGING_FILL_RATE", "{\"value\": 101}")
                .andExpect(status().isUnprocessableContent());
        send(HttpMethod.PUT, "/parametres/PACKAGING_FILL_RATE", "{\"value\": 80}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.value").value(80));
    }

    private static String town(String name, String postalCode) {
        return "{\"name\": \"%s\", \"postalCode\": \"%s\"}".formatted(name, postalCode);
    }

    private static String fee(String label, int maxWeight, int price) {
        return "{\"label\": \"%s\", \"maxWeightGrams\": %d, \"priceCents\": %d}".formatted(label, maxWeight, price);
    }

    private int create(String path, String body) throws Exception {
        String response = send(HttpMethod.POST, path, body)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private ResultActions send(HttpMethod method, String path, String body) throws Exception {
        return mockMvc.perform(
                request(method, path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
