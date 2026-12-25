package com.digicheese.digi_v2.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.AddressInputDTO;
import com.digicheese.digi_v2.dtos.CustomerDTO;
import com.digicheese.digi_v2.dtos.CustomerInputDTO;
import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.OrderCreateDTO;
import com.digicheese.digi_v2.dtos.OrderDTO;
import com.digicheese.digi_v2.dtos.OrderLineInputDTO;
import com.digicheese.digi_v2.dtos.PackagingChoiceDTO;
import com.digicheese.digi_v2.dtos.ParcelDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.OrderStatus;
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
import com.digicheese.digi_v2.services.IHistoryService;
import com.digicheese.digi_v2.services.IOrderPackagingService;
import com.digicheese.digi_v2.services.IOrderService;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
@WithMockUser(username = "anna@example.com", roles = "ADMIN")
class OrderPackagingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TownRepository townRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private StockRepository stockRepository;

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
    private IHistoryService historyService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Item mug;
    private Item tray;
    private Packaging small;
    private Packaging medium;
    private Packaging large;
    private CustomerDTO customer;

    // Committed data: every action runs in its own transaction, as in the application
    @BeforeEach
    void createData() {
        Town town = townRepository.save(new Town("Nantes", "44000"));
        mug = createItem("Tasse", 300, 100, 5);
        tray = createItem("Plateau", 900, 200, 1);
        small = packagingRepository.save(new Packaging("Petit", 150, 150, 150, 100));
        medium = packagingRepository.save(new Packaging("Moyen", 300, 300, 300, 200));
        large = packagingRepository.save(new Packaging("Grand", 600, 600, 600, 2000));
        shippingFeeRepository.save(new ShippingFee("1 kg", 1000, 790));
        shippingFeeRepository.save(new ShippingFee("2 kg", 2000, 990));
        customer = customerService.create(new CustomerInputDTO(
                null,
                "Durand",
                "Alix",
                null,
                null,
                List.of(new AddressInputDTO(null, "1", "rue A", null, null, null, town.getId()))));
    }

    @AfterEach
    void deleteData() {
        jdbcTemplate.execute("ALTER TABLE history_entries DROP CONSTRAINT IF EXISTS failure");
        jdbcTemplate.execute(
                "TRUNCATE inventory_lines, order_lines, orders, addresses, customers, stocks, items, towns, packagings,"
                        + " shipping_fees, history_entries");
        jdbcTemplate.update("UPDATE settings SET value = 85 WHERE code = 'PACKAGING_FILL_RATE'");
    }

    @Test
    void proposesPackagingsWithoutSavingAnything() throws Exception {
        int id = createOrder(line(tray, 1));

        send(HttpMethod.GET, path(id), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemsVolumeMm3").value(8_000_000))
                .andExpect(jsonPath("$.itemsWeightGrams").value(900))
                .andExpect(jsonPath("$.fillRatePercent").value(85))
                .andExpect(jsonPath("$.recommendedPackagingId").value(medium.getId()))
                .andExpect(jsonPath("$.packagings.length()").value(2))
                .andExpect(jsonPath("$.packagings[0].fillPercent").value(30))
                .andExpect(jsonPath("$.packagings[0].totalWeightGrams").value(1100))
                .andExpect(jsonPath("$.packagings[0].shippingCents").value(990))
                .andExpect(jsonPath("$.packagings[1].name").value("Grand"))
                .andExpect(jsonPath("$.packagings[1].unavailableReason")
                        .value("Aucune tranche de frais d'envoi ne couvre un poids de 2900 g"))
                .andExpect(jsonPath("$.rejectedPackagings[0].name").value("Petit"))
                .andExpect(jsonPath("$.rejectedPackagings[0].reason").value("Article trop grand : Plateau"));

        assertThat(orderService.getById(id).status()).isEqualTo(OrderStatus.PENDING);
        assertThat(quantity(tray)).isEqualTo(1);
        assertThat(orderService.getHistory(id)).hasSize(1);
    }

    @Test
    void savesACopyOfTheChosenPackagingAndTakesTheStock() throws Exception {
        int id = createOrder(line(mug, 2));
        validate(id, medium)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ONGOING"))
                .andExpect(jsonPath("$.lines[0].availableQuantity").value(3));
        medium.setName("Autre");
        medium.setWeightGrams(1);
        packagingRepository.save(medium);
        jdbcTemplate.update("UPDATE shipping_fees SET price_cents = 1");
        jdbcTemplate.update("UPDATE settings SET value = 10 WHERE code = 'PACKAGING_FILL_RATE'");
        jdbcTemplate.update("UPDATE items SET weight_grams = 1, length_mm = 1");

        assertThat(orderService.getById(id).parcel())
                .isEqualTo(new ParcelDTO("Moyen", 300, 300, 300, 200, 2_000_000, 85, 800, "1 kg", 790));
        assertThat(quantity(mug)).isEqualTo(3);
        assertThat(orderService.getHistory(id))
                .extracting(HistoryEntryDTO::detail)
                .containsExactly(
                        "Statut : En attente → En préparation",
                        "Conditionnement validé : emballage Moyen",
                        "Commande créée");
        assertThat(historyService.getHistory(HistoryType.STOCK, stockId(mug)))
                .singleElement()
                .satisfies(entry -> {
                    assertThat(entry.detail()).isEqualTo("Sortie de 2 pour la commande " + id + " : 5 → 3");
                    assertThat(entry.author()).isEqualTo("anna@example.com");
                });

        send(HttpMethod.GET, path(id), "").andExpect(status().isConflict());
        validate(id, medium).andExpect(status().isConflict());
        send(HttpMethod.DELETE, "/emballages/" + medium.getId(), "").andExpect(status().isConflict());
        send(HttpMethod.DELETE, "/emballages/" + small.getId(), "").andExpect(status().isNoContent());
        send(HttpMethod.POST, "/commandes/" + id + "/expedition", "{}").andExpect(status().isOk());
    }

    @Test
    void refusesInvalidChoicesAndKeepsTheOrderPending() throws Exception {
        int id = createOrder(line(tray, 1));

        validate(id, small)
                .andExpect(status().isUnprocessableContent())
                .andExpect(
                        jsonPath("$.message").value("L'emballage Petit ne convient pas. Article trop grand : Plateau"));
        validate(id, large).andExpect(status().isUnprocessableContent());
        send(HttpMethod.POST, path(id), "{\"packagingId\": -1}").andExpect(status().isUnprocessableContent());
        send(HttpMethod.GET, "/commandes/-1/conditionnement", "").andExpect(status().isNotFound());

        checkNothingChanged(id, tray, 1);
    }

    @Test
    void explainsWhyNoPackagingIsValid() throws Exception {
        int id = createOrder(line(mug, 5));
        jdbcTemplate.update("UPDATE settings SET value = 2 WHERE code = 'PACKAGING_FILL_RATE'");
        expectNoPackaging(id, "le volume des articles dépasse les 2 % de remplissage autorisés");
        jdbcTemplate.update("UPDATE items SET length_mm = 601");
        expectNoPackaging(id, "article trop grand pour tous les emballages (Tasse)");
        packagingRepository.deleteAll();
        expectNoPackaging(id, "aucun emballage n'est enregistré");

        assertThat(orderService.getById(id).status()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void usesTheFillRateChangedByTheAdministrator() throws Exception {
        int id = createOrder(line(mug, 1));
        send(HttpMethod.GET, path(id), "")
                .andExpect(jsonPath("$.recommendedPackagingId").value(small.getId()));

        send(HttpMethod.PUT, "/parametres/PACKAGING_FILL_RATE", "{\"value\": 20}")
                .andExpect(status().isOk());

        send(HttpMethod.GET, path(id), "")
                .andExpect(jsonPath("$.recommendedPackagingId").value(medium.getId()))
                .andExpect(jsonPath("$.rejectedPackagings[0].reason")
                        .value("Volume dépassé : remplissage de 30 % pour 20 % autorisés"));
    }

    @Test
    void refusesWhenTheStockDisappearedSinceTheOrder() throws Exception {
        int id = createOrder(line(mug, 2), line(tray, 1));
        jdbcTemplate.update("UPDATE stocks SET quantity = 0 WHERE item_id = " + tray.getId());

        validate(id, medium)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("Stock insuffisant : Plateau (demandé 1, disponible 0)"));

        checkNothingChanged(id, mug, 5);
    }

    @Test
    void savesNothingWhenTheLastStepFails() throws Exception {
        int id = createOrder(line(mug, 2));
        jdbcTemplate.execute(
                "ALTER TABLE history_entries ADD CONSTRAINT failure CHECK (detail NOT LIKE 'Statut%') NOT VALID");

        validate(id, medium).andExpect(status().isConflict());

        checkNothingChanged(id, mug, 5);
        assertThat(historyService.getHistory(HistoryType.STOCK, stockId(mug))).isEmpty();
    }

    @RepeatedTest(3)
    void onlyOneOrderGetsTheLastItem() throws Exception {
        int first = createOrder(line(tray, 1));
        int second = createOrder(line(tray, 1));

        assertThat(validateTogether(first, second)).containsExactlyInAnyOrder(true, false);

        assertThat(quantity(tray)).isZero();
        assertThat(List.of(
                        orderService.getById(first).status(),
                        orderService.getById(second).status()))
                .containsExactlyInAnyOrder(OrderStatus.ONGOING, OrderStatus.PENDING);
    }

    @RepeatedTest(3)
    void takesTheStockOnceWhenTheSameOrderIsValidatedTwice() throws Exception {
        int id = createOrder(line(mug, 2));

        assertThat(validateTogether(id, id)).containsExactlyInAnyOrder(true, false);

        assertThat(quantity(mug)).isEqualTo(3);
        assertThat(orderService.getHistory(id)).hasSize(3);
    }

    @RepeatedTest(5)
    void ordersSharingItemsInOppositeOrderDoNotBlockEachOther() throws Exception {
        jdbcTemplate.update("UPDATE stocks SET quantity = 2");
        int first = createOrder(line(mug, 1), line(tray, 1));
        int second = createOrder(line(tray, 1), line(mug, 1));

        assertThat(validateTogether(first, second)).containsExactly(true, true);

        assertThat(quantity(mug) + quantity(tray)).isZero();
    }

    private List<Boolean> validateTogether(int first, int second) throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            CyclicBarrier start = new CyclicBarrier(2);
            Future<Boolean> firstResult = executor.submit(validation(first, start));
            Future<Boolean> secondResult = executor.submit(validation(second, start));
            return List.of(firstResult.get(), secondResult.get());
        }
    }

    // A deadlock would raise another exception and fail the test
    private Callable<Boolean> validation(int orderId, CyclicBarrier start) {
        return () -> {
            start.await();
            try {
                orderPackagingService.validate(orderId, new PackagingChoiceDTO(medium.getId()));
                return true;
            } catch (BusinessRuleException | BusinessConflictException exception) {
                return false;
            }
        };
    }

    private void checkNothingChanged(int orderId, Item item, int expectedQuantity) {
        OrderDTO order = orderService.getById(orderId);
        assertThat(order.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.parcel()).isNull();
        assertThat(orderService.getHistory(orderId)).hasSize(1);
        assertThat(quantity(item)).isEqualTo(expectedQuantity);
    }

    private void expectNoPackaging(int id, String reason) throws Exception {
        send(HttpMethod.GET, path(id), "")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message")
                        .value("Aucun emballage ne convient à la commande " + id + " : " + reason));
    }

    private Item createItem(String name, int weight, int size, int quantity) {
        Item item = itemRepository.save(new Item(name, weight, size, size, size, 0, 0));
        stockRepository.save(new Stock(item, quantity));
        return item;
    }

    private int createOrder(OrderLineInputDTO... lines) {
        return orderService
                .create(new OrderCreateDTO(
                        customer.id(), customer.addresses().getFirst().id(), null, List.of(lines)))
                .id();
    }

    private static OrderLineInputDTO line(Item item, int quantity) {
        return new OrderLineInputDTO(item.getId(), quantity);
    }

    private int quantity(Item item) {
        return jdbcTemplate.queryForObject(
                "SELECT quantity FROM stocks WHERE item_id = " + item.getId(), Integer.class);
    }

    private int stockId(Item item) {
        return jdbcTemplate.queryForObject("SELECT id FROM stocks WHERE item_id = " + item.getId(), Integer.class);
    }

    private static String path(int orderId) {
        return "/commandes/" + orderId + "/conditionnement";
    }

    private ResultActions validate(int orderId, Packaging packaging) throws Exception {
        return send(HttpMethod.POST, path(orderId), "{\"packagingId\": " + packaging.getId() + "}");
    }

    private ResultActions send(HttpMethod method, String path, String body) throws Exception {
        return mockMvc.perform(
                request(method, path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
