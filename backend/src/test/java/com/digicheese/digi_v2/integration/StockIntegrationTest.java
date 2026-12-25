package com.digicheese.digi_v2.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.repositories.ItemRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
@WithMockUser(roles = "OP_STOCK")
class StockIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private StockRepository stockRepository;

    @BeforeEach
    void createStocks() {
        create(new Item("Tasse bleue", 300, 100, 90, 80, 40, 1000), 12);
        create(new Item("Grande tasse", 500, 3000, 2000, 1000, 60, 1000), 0);
        create(new Item("Planche 100% bois", 900, 350, 220, 20, 120, 1000), 5);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OP_COLIS", "OP_STOCK"})
    void isReadableByEveryRole(String role) throws Exception {
        mockMvc.perform(get("/stocks")
                        .with(SecurityMockMvcRequestPostProcessors.user("user").roles(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void returnsTheStoredQuantitiesAndTheComputedVolume() throws Exception {
        mockMvc.perform(get("/stocks").param("name", "TASSE"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].itemName").value("Grande tasse"))
                .andExpect(jsonPath("$.content[0].quantity").value(0))
                .andExpect(jsonPath("$.content[0].volumeMm3").value(6_000_000_000L))
                .andExpect(jsonPath("$.content[1].itemName").value("Tasse bleue"))
                .andExpect(jsonPath("$.content[1].quantity").value(12))
                .andExpect(jsonPath("$.content[1].volumeMm3").value(720_000));
    }

    @Test
    void treatsWildcardsAsPlainText() throws Exception {
        mockMvc.perform(get("/stocks").param("name", "%"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].itemName").value("Planche 100% bois"));
    }

    @Test
    void sortsAndPaginates() throws Exception {
        mockMvc.perform(get("/stocks")
                        .param("sort", "QUANTITY")
                        .param("direction", "DESC")
                        .param("size", "2")
                        .param("page", "1"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].quantity").value(0))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @ParameterizedTest
    @CsvSource({"page, -1", "page, 2147483647", "size, 0", "size, 101", "sort, password", "page, abc"})
    void refusesInvalidParameters(String parameter, String value) throws Exception {
        mockMvc.perform(get("/stocks").param(parameter, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors." + parameter).isNotEmpty());
    }

    private void create(Item item, int quantity) {
        stockRepository.save(new Stock(itemRepository.save(item), quantity));
    }
}
