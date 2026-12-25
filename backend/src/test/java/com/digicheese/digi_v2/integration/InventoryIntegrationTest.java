package com.digicheese.digi_v2.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.AddressInputDTO;
import com.digicheese.digi_v2.dtos.CustomerDTO;
import com.digicheese.digi_v2.dtos.CustomerInputDTO;
import com.digicheese.digi_v2.dtos.InventoryInputDTO;
import com.digicheese.digi_v2.dtos.InventoryLineInputDTO;
import com.digicheese.digi_v2.dtos.OrderCreateDTO;
import com.digicheese.digi_v2.dtos.OrderLineInputDTO;
import com.digicheese.digi_v2.dtos.PackagingChoiceDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Packaging;
import com.digicheese.digi_v2.models.ShippingFee;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.models.Town;
import com.digicheese.digi_v2.repositories.ItemRepository;
import com.digicheese.digi_v2.repositories.PackagingRepository;
import com.digicheese.digi_v2.repositories.ShippingFeeRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import com.digicheese.digi_v2.repositories.TownRepository;
import com.digicheese.digi_v2.services.ICustomerService;
import com.digicheese.digi_v2.services.IInventoryService;
import com.digicheese.digi_v2.services.IOrderPackagingService;
import com.digicheese.digi_v2.services.IOrderService;
import com.digicheese.digi_v2.services.IStockService;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
@WithMockUser(username = "mike@example.com", roles = "OP_STOCK")
class InventoryIntegrationTest {

    private static final int INITIAL_QUANTITY = 10;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private TownRepository townRepository;

    @Autowired
    private PackagingRepository packagingRepository;

    @Autowired
    private ShippingFeeRepository shippingFeeRepository;

    @Autowired
    private ICustomerService customerService;

    @Autowired
    private IOrderService orderService;

    @Autowired
    private IOrderPackagingService orderPackagingService;

    @Autowired
    private IInventoryService inventoryService;

    @Autowired
    private IStockService stockService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Stock mug;
    private Stock tray;
    private Stock knife;

    // Committed data: every action runs in its own transaction, as in the application
    @BeforeEach
    void createStocks() {
        mug = createStock("Tasse");
        tray = createStock("Plateau");
        knife = createStock("Couteau");
    }

    @AfterEach
    void deleteData() {
        jdbcTemplate.execute("TRUNCATE inventory_lines, inventories, order_lines, orders, addresses, customers, stocks,"
                + " items, towns, packagings, shipping_fees, history_entries");
    }

    @Test
    void correctsAQuantityAndRecordsTheMovement() throws Exception {
        correct(mug, 10, 7, "LOSS", "Carton tombé")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemName").value("Tasse"))
                .andExpect(jsonPath("$.quantity").value(7));
        correct(mug, 7, 0, "CORRECTION", "").andExpect(status().isOk());

        send(HttpMethod.GET, path(mug), "").andExpect(jsonPath("$.quantity").value(0));
        send(HttpMethod.GET, path(mug) + "/mouvements?size=1", "")
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].detail").value("Correction : 7 → 0"));
        send(HttpMethod.GET, path(mug) + "/mouvements?size=1&page=1", "")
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
        send(HttpMethod.GET, "/stocks/-1", "").andExpect(status().isNotFound());
        send(HttpMethod.GET, "/stocks/-1/mouvements", "").andExpect(status().isNotFound());
        send(HttpMethod.GET, "/inventaires/-1", "").andExpect(status().isNotFound());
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

        assertThat(List.of(quantity(mug), quantity(tray), quantity(knife))).containsExactly(8, 10, 10);
        send(HttpMethod.GET, "/inventaires/" + id, "")
                .andExpect(jsonPath("$.lines[0].itemName").value("Plateau"))
                .andExpect(jsonPath("$.lines[0].gap").value(0))
                .andExpect(jsonPath("$.lines[1].itemName").value("Tasse"))
                .andExpect(jsonPath("$.lines[1].expectedQuantity").value(10))
                .andExpect(jsonPath("$.lines[1].countedQuantity").value(8))
                .andExpect(jsonPath("$.lines[1].gap").value(-2));
        send(HttpMethod.GET, path(mug) + "/mouvements", "")
                .andExpect(jsonPath("$.content[0].detail").value("Inventaire " + id + " : 10 → 8"));
        send(HttpMethod.GET, path(knife) + "/mouvements", "")
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void listsTheInventoriesPageByPageWithTheirGaps() throws Exception {
        send(HttpMethod.POST, "/inventaires", inventory("Premier", line(mug, 10, 10)));
        send(HttpMethod.POST, "/inventaires", inventory("Second", line(mug, 10, 9), line(tray, 10, 10)));

        send(HttpMethod.GET, "/inventaires?size=1", "")
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].comment").value("Second"))
                .andExpect(jsonPath("$.content[0].itemCount").value(2))
                .andExpect(jsonPath("$.content[0].gapCount").value(1));
        send(HttpMethod.GET, "/inventaires?size=1&page=1", "")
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
        send(HttpMethod.DELETE, "/inventaires/" + id, "").andExpect(status().isMethodNotAllowed());
        mockMvc.perform(request(HttpMethod.DELETE, "/articles/" + mug.getItem().getId())
                        .with(user("john").roles("ADMIN")))
                .andExpect(status().isNoContent());

        send(HttpMethod.GET, "/inventaires/" + id, "")
                .andExpect(jsonPath("$.lines[0].itemId").isEmpty())
                .andExpect(jsonPath("$.lines[0].itemName").value("Tasse"))
                .andExpect(jsonPath("$.lines[0].gap").value(-10));
    }

    @Test
    void appliesTheRightsOfEachRole() throws Exception {
        for (String url : List.of(path(mug) + "/mouvements", "/inventaires", "/documents/etat-des-stocks.pdf")) {
            checkAccess(HttpMethod.GET, url, "", "ADMIN", 200);
            checkAccess(HttpMethod.GET, url, "", "OP_STOCK", 200);
            checkAccess(HttpMethod.GET, url, "", "OP_COLIS", 403);
        }
        for (String url : List.of(
                "/inventaires/1",
                "/documents/etat-des-stocks.csv",
                "/documents/feuille-de-comptage.pdf",
                "/documents/inventaires/1")) {
            checkAccess(HttpMethod.GET, url, "", "OP_COLIS", 403);
        }
        checkAccess(HttpMethod.GET, path(mug), "", "OP_COLIS", 200);
        checkAccess(HttpMethod.PUT, path(mug) + "/quantite", correction(10, 9, "LOSS", null), "OP_COLIS", 403);
        checkAccess(HttpMethod.POST, "/inventaires", inventory(null, line(mug, 10, 9)), "OP_COLIS", 403);
        checkNothingChanged();
        checkAccess(HttpMethod.PUT, path(mug) + "/quantite", correction(10, 9, "LOSS", null), "ADMIN", 200);
        checkAccess(HttpMethod.POST, "/inventaires", inventory(null, line(mug, 9, 8)), "ADMIN", 201);
    }

    @RepeatedTest(5)
    void anInventoryAndAPackagingValidationNeverOverwriteEachOther() throws Exception {
        Packaging box = packagingRepository.save(new Packaging("Carton", 500, 500, 500, 100));
        shippingFeeRepository.save(new ShippingFee("10 kg", 10_000, 790));
        CustomerDTO customer = createCustomer();
        int orderId = orderService
                .create(new OrderCreateDTO(
                        customer.id(),
                        customer.addresses().getFirst().id(),
                        null,
                        List.of(orderLine(tray), orderLine(mug))))
                .id();

        List<Boolean> results = runTogether(
                () -> orderPackagingService.validate(orderId, new PackagingChoiceDTO(box.getId())),
                () -> count(List.of(countedLine(mug, 5), countedLine(tray, 5))));

        // The order always succeeds: 5 items remain after the inventory, which is refused if it comes second
        assertThat(results.getFirst()).isTrue();
        int expected = results.getLast() ? 4 : 9;
        assertThat(List.of(quantity(mug), quantity(tray))).containsExactly(expected, expected);
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM inventories", Integer.class))
                .isEqualTo(results.getLast() ? 1 : 0);
    }

    @RepeatedTest(5)
    void twoInventoriesInOppositeOrderDoNotBlockEachOther() throws Exception {
        List<InventoryLineInputDTO> lines = List.of(countedLine(mug, 5), countedLine(tray, 5), countedLine(knife, 5));

        assertThat(runTogether(() -> count(lines), () -> count(lines.reversed())))
                .containsExactlyInAnyOrder(true, false);
    }

    private Object count(List<InventoryLineInputDTO> lines) {
        return inventoryService.create(new InventoryInputDTO(null, lines));
    }

    // Returns whether each action succeeded. A deadlock would raise another exception and fail the test.
    private static List<Boolean> runTogether(Callable<?>... actions) throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(actions.length)) {
            CyclicBarrier start = new CyclicBarrier(actions.length);
            List<Future<Boolean>> results = Arrays.stream(actions)
                    .map(action -> executor.submit(() -> {
                        start.await();
                        try {
                            action.call();
                            return true;
                        } catch (BusinessConflictException exception) {
                            return false;
                        }
                    }))
                    .toList();
            return List.of(results.getFirst().get(), results.getLast().get());
        }
    }

    private CustomerDTO createCustomer() {
        Town town = townRepository.save(new Town("Nantes", "44000"));
        return customerService.create(new CustomerInputDTO(
                null,
                "Durand",
                "Alix",
                null,
                null,
                List.of(new AddressInputDTO(null, "1", "rue A", null, null, null, town.getId()))));
    }

    private Stock createStock(String name) {
        Item item = itemRepository.save(new Item(name, 100, 50, 50, 50, 1, 100));
        return stockRepository.save(new Stock(item, INITIAL_QUANTITY));
    }

    private void checkNothingChanged() {
        assertThat(jdbcTemplate.queryForList("SELECT DISTINCT quantity FROM stocks", Integer.class))
                .isEqualTo(Collections.singletonList(INITIAL_QUANTITY));
        for (String table : List.of("inventories", "inventory_lines", "history_entries")) {
            assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM " + table, Integer.class))
                    .isZero();
        }
    }

    private void checkAccess(HttpMethod method, String url, String body, String role, int expected) throws Exception {
        mockMvc.perform(request(method, url)
                        .with(user("someone").roles(role))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is(expected));
    }

    private int quantity(Stock stock) {
        return stockService.getById(stock.getId()).quantity();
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

    private static OrderLineInputDTO orderLine(Stock stock) {
        return new OrderLineInputDTO(stock.getItem().getId(), 1);
    }

    private static String path(Stock stock) {
        return "/stocks/" + stock.getId();
    }

    private ResultActions send(HttpMethod method, String url, String body) throws Exception {
        return mockMvc.perform(
                request(method, url).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
