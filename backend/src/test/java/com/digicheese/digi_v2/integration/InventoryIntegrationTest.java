package com.digicheese.digi_v2.integration;

import static com.digicheese.digi_v2.integration.Concurrency.runTogether;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.InventoryInputDTO;
import com.digicheese.digi_v2.dtos.InventoryLineInputDTO;
import com.digicheese.digi_v2.dtos.PackagingChoiceDTO;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Packaging;
import com.digicheese.digi_v2.models.ShippingFee;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.repositories.PackagingRepository;
import com.digicheese.digi_v2.repositories.ShippingFeeRepository;
import com.digicheese.digi_v2.services.IInventoryService;
import com.digicheese.digi_v2.services.IOrderPackagingService;
import com.digicheese.digi_v2.services.IOrderService;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.ResultActions;

@WithMockUser(username = "mike@example.com", roles = "OP_STOCK")
class InventoryIntegrationTest extends CommittedDataTest {

    private static final int INITIAL_QUANTITY = 10;

    @Autowired
    private PackagingRepository packagingRepository;

    @Autowired
    private ShippingFeeRepository shippingFeeRepository;

    @Autowired
    private IOrderService orderService;

    @Autowired
    private IOrderPackagingService orderPackagingService;

    @Autowired
    private IInventoryService inventoryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Stock mug;
    private Stock tray;
    private Stock knife;

    @BeforeEach
    void createStocks() {
        mug = createStock("Tasse");
        tray = createStock("Plateau");
        knife = createStock("Couteau");
    }

    @Test
    void correctsAQuantityAndRecordsTheMovement() throws Exception {
        correct(mug, 10, 7, "LOSS", "Carton tombé")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemName").value("Tasse"))
                .andExpect(jsonPath("$.quantity").value(7));
        correct(mug, 7, 0, "CORRECTION", "").andExpect(status().isOk());

        send(HttpMethod.GET, path(mug)).andExpect(jsonPath("$.quantity").value(0));
        send(HttpMethod.GET, path(mug) + "/mouvements?size=1")
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].detail").value("Correction : 7 → 0"));
        send(HttpMethod.GET, path(mug) + "/mouvements?size=1&page=1")
                .andExpect(jsonPath("$.content[0].author").value("mike@example.com"))
                .andExpect(jsonPath("$.content[0].detail").value("Casse ou perte : 10 → 7. Carton tombé"));
    }

    @Test
    void refusesACorrectionBasedOnAnOldQuantity() throws Exception {
        correct(mug, 12, 15, "RECEPTION", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Le stock de l'article Tasse a changé entre-temps, quantité actuelle : 10"))
                .andExpect(jsonPath("$.fieldErrors.expectedQuantity").value("Quantité actuelle : 10"));

        checkNothingChanged();
    }

    @ParameterizedTest
    @CsvSource({"9, RECEPTION", "11, LOSS", "10, CORRECTION"})
    void refusesAQuantityContradictingTheReason(int quantity, String reason) throws Exception {
        correct(mug, 10, quantity, reason, null)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.fieldErrors.quantity").isNotEmpty());

        checkNothingChanged();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{'expectedQuantity': 10, 'quantity': -1, 'reason': 'LOSS'}",
                "{'expectedQuantity': 10, 'quantity': 1.5, 'reason': 'LOSS'}",
                "{'expectedQuantity': 10, 'quantity': 1000001, 'reason': 'RECEPTION'}",
                "{'expectedQuantity': 10, 'quantity': 5}",
                "{'expectedQuantity': 10, 'quantity': 5, 'reason': 'VOL'}",
                "{'expectedQuantity': 10, 'reason': 'LOSS'}",
                "{'quantity': 5, 'reason': 'LOSS'}"
            })
    void refusesIncompleteOrInvalidCorrections(String body) throws Exception {
        send(HttpMethod.PUT, path(mug) + "/quantite", body.replace('\'', '"')).andExpect(status().isBadRequest());

        checkNothingChanged();
    }

    @Test
    void answersNotFoundForAnUnknownStockOrInventory() throws Exception {
        send(HttpMethod.GET, "/stocks/-1").andExpect(status().isNotFound());
        send(HttpMethod.GET, "/stocks/-1/mouvements").andExpect(status().isNotFound());
        send(HttpMethod.GET, "/inventaires/-1").andExpect(status().isNotFound());
        send(HttpMethod.PUT, "/stocks/-1/quantite", correction(1, 2, "RECEPTION", null))
                .andExpect(status().isNotFound());
    }

    @Test
    void savesAPartialInventoryWithoutTouchingTheOtherItems() throws Exception {
        send(HttpMethod.POST, "/inventaires", inventory("Rayon A", line(mug, 10, 8), line(tray, 10, 10)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.author").value("mike@example.com"))
                .andExpect(jsonPath("$.comment").value("Rayon A"))
                .andExpect(jsonPath("$.lines.length()").value(2));
        int id = jdbcTemplate.queryForObject("SELECT max(id) FROM inventories", Integer.class);

        assertThat(List.of(quantity(mug.getItem()), quantity(tray.getItem()), quantity(knife.getItem())))
                .containsExactly(8, 10, 10);
        send(HttpMethod.GET, "/inventaires/" + id)
                .andExpect(jsonPath("$.lines[0].itemName").value("Plateau"))
                .andExpect(jsonPath("$.lines[0].gap").value(0))
                .andExpect(jsonPath("$.lines[1].itemName").value("Tasse"))
                .andExpect(jsonPath("$.lines[1].expectedQuantity").value(10))
                .andExpect(jsonPath("$.lines[1].countedQuantity").value(8))
                .andExpect(jsonPath("$.lines[1].gap").value(-2));
        send(HttpMethod.GET, path(mug) + "/mouvements")
                .andExpect(jsonPath("$.content[0].detail").value("Inventaire " + id + " : 10 → 8"));
        send(HttpMethod.GET, path(knife) + "/mouvements")
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void listsTheInventoriesPageByPageWithTheirGaps() throws Exception {
        send(HttpMethod.POST, "/inventaires", inventory("Premier", line(mug, 10, 10)));
        send(HttpMethod.POST, "/inventaires", inventory("Second", line(mug, 10, 9), line(tray, 10, 10)));

        send(HttpMethod.GET, "/inventaires?size=1")
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].comment").value("Second"))
                .andExpect(jsonPath("$.content[0].itemCount").value(2))
                .andExpect(jsonPath("$.content[0].gapCount").value(1));
        send(HttpMethod.GET, "/inventaires?size=1&page=1")
                .andExpect(jsonPath("$.content[0].comment").value("Premier"))
                .andExpect(jsonPath("$.content[0].gapCount").value(0));
    }

    @Test
    void refusesTheWholeInventoryWhenOneStockHasChanged() throws Exception {
        send(HttpMethod.POST, "/inventaires", inventory(null, line(mug, 10, 8), line(tray, 9, 9), line(knife, 11, 3)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.fieldErrors.length()").value(2))
                .andExpect(
                        jsonPath("$.fieldErrors['lines[1].expectedQuantity']").value("Quantité actuelle : 10"))
                .andExpect(
                        jsonPath("$.fieldErrors['lines[2].expectedQuantity']").value("Quantité actuelle : 10"));

        checkNothingChanged();
    }

    @Test
    void refusesUnknownAndRepeatedItems() throws Exception {
        String unknown = "{\"itemId\": -1, \"expectedQuantity\": 1, \"countedQuantity\": 1}";
        send(HttpMethod.POST, "/inventaires", inventory(null, line(mug, 10, 8), unknown, line(mug, 10, 9)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.fieldErrors['lines[1].itemId']").value("Article inconnu"))
                .andExpect(jsonPath("$.fieldErrors['lines[2].itemId']").value("Article compté plusieurs fois"));

        checkNothingChanged();
    }

    @Test
    void reportsInvalidQuantitiesLineByLine() throws Exception {
        String empty = "{\"itemId\": " + tray.getItem().getId() + ", \"expectedQuantity\": 10}";
        send(HttpMethod.POST, "/inventaires", inventory(null, line(mug, 10, -1), empty))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['lines[0].countedQuantity']").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors['lines[1].countedQuantity']").isNotEmpty());
        send(HttpMethod.POST, "/inventaires", inventory(null)).andExpect(status().isBadRequest());

        checkNothingChanged();
    }

    @Test
    void neverChangesASavedInventory() throws Exception {
        send(HttpMethod.POST, "/inventaires", inventory(null, line(mug, 10, 0)));
        int id = jdbcTemplate.queryForObject("SELECT max(id) FROM inventories", Integer.class);

        send(HttpMethod.PUT, "/inventaires/" + id, "{}").andExpect(status().isMethodNotAllowed());
        send(HttpMethod.DELETE, "/inventaires/" + id).andExpect(status().isMethodNotAllowed());
        perform(request(HttpMethod.DELETE, "/articles/" + mug.getItem().getId())
                        .with(user("john").roles("ADMIN")))
                .andExpect(status().isNoContent());

        send(HttpMethod.GET, "/inventaires/" + id)
                .andExpect(jsonPath("$.lines[0].itemId").isEmpty())
                .andExpect(jsonPath("$.lines[0].itemName").value("Tasse"))
                .andExpect(jsonPath("$.lines[0].gap").value(-10));
    }

    @RepeatedTest(5)
    void anInventoryAndAPackagingValidationNeverOverwriteEachOther() throws Exception {
        Packaging box = packagingRepository.save(new Packaging("Carton", 500, 500, 500, 100));
        shippingFeeRepository.save(new ShippingFee("10 kg", 10_000, 790));
        int orderId = createOrder(
                createCustomer("Durand", "Alix", null), null, line(tray.getItem(), 1), line(mug.getItem(), 1));

        List<Boolean> results = runTogether(
                () -> orderPackagingService.validate(orderId, new PackagingChoiceDTO(box.getId())),
                () -> saveInventory(List.of(countedLine(mug, 5), countedLine(tray, 5))));

        // The order always succeeds: 5 items remain after the inventory, which is refused if it comes second
        assertThat(results.getFirst()).isTrue();
        int expected = results.getLast() ? 4 : 9;
        assertThat(List.of(quantity(mug.getItem()), quantity(tray.getItem()))).containsExactly(expected, expected);
        assertThat(count("inventories")).isEqualTo(results.getLast() ? 1 : 0);
    }

    @RepeatedTest(5)
    void twoInventoriesInOppositeOrderDoNotBlockEachOther() throws Exception {
        List<InventoryLineInputDTO> lines = List.of(countedLine(mug, 5), countedLine(tray, 5), countedLine(knife, 5));

        assertThat(runTogether(() -> saveInventory(lines), () -> saveInventory(lines.reversed())))
                .containsExactlyInAnyOrder(true, false);
    }

    private void saveInventory(List<InventoryLineInputDTO> lines) {
        inventoryService.create(new InventoryInputDTO(null, lines));
    }

    private Stock createStock(String name) {
        return createStock(new Item(name, 100, 50, 50, 50, 1, 100), INITIAL_QUANTITY);
    }

    private void checkNothingChanged() {
        assertThat(jdbcTemplate.queryForList("SELECT DISTINCT quantity FROM stocks", Integer.class))
                .isEqualTo(Collections.singletonList(INITIAL_QUANTITY));
        for (String table : List.of("inventories", "inventory_lines", "history_entries")) {
            assertThat(count(table)).isZero();
        }
    }

    private ResultActions correct(Stock stock, int expected, int quantity, String reason, String comment)
            throws Exception {
        return send(HttpMethod.PUT, path(stock) + "/quantite", correction(expected, quantity, reason, comment));
    }

    private static String correction(int expected, int quantity, String reason, String comment) {
        return "{\"expectedQuantity\": " + expected + ", \"quantity\": " + quantity + ", \"reason\": \"" + reason
                + "\", \"comment\": " + quote(comment) + "}";
    }

    private static String inventory(String comment, String... lines) {
        return "{\"comment\": " + quote(comment) + ", \"lines\": "
                + Arrays.stream(lines).collect(Collectors.joining(",", "[", "]")) + "}";
    }

    private static String line(Stock stock, int expected, int counted) {
        return "{\"itemId\": " + stock.getItem().getId() + ", \"expectedQuantity\": " + expected
                + ", \"countedQuantity\": " + counted + "}";
    }

    private static String quote(String text) {
        return text == null ? "null" : '"' + text + '"';
    }

    private static InventoryLineInputDTO countedLine(Stock stock, int counted) {
        return new InventoryLineInputDTO(stock.getItem().getId(), INITIAL_QUANTITY, counted);
    }

    private static String path(Stock stock) {
        return "/stocks/" + stock.getId();
    }
}
