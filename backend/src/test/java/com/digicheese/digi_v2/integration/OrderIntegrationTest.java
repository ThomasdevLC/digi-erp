package com.digicheese.digi_v2.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.AddressInputDTO;
import com.digicheese.digi_v2.dtos.CustomerDTO;
import com.digicheese.digi_v2.dtos.CustomerInputDTO;
import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.OrderCreateDTO;
import com.digicheese.digi_v2.dtos.OrderLineDTO;
import com.digicheese.digi_v2.dtos.OrderLineInputDTO;
import com.digicheese.digi_v2.dtos.OrderUpdateDTO;
import com.digicheese.digi_v2.dtos.ShipmentDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.OrderStatus;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.models.Town;
import com.digicheese.digi_v2.repositories.ItemRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import com.digicheese.digi_v2.repositories.TownRepository;
import com.digicheese.digi_v2.services.ICustomerService;
import com.digicheese.digi_v2.services.IOrderService;
import com.digicheese.digi_v2.services.IOrderStatusService;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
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
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
@WithMockUser(username = "anna@example.com", roles = "OP_COLIS")
class OrderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TownRepository townRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private ICustomerService customerService;

    @Autowired
    private IOrderService orderService;

    @Autowired
    private IOrderStatusService orderStatusService;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Town town;
    private Item mug;
    private Item tray;
    private CustomerDTO customer;

    // Committed data: every action runs in its own transaction, as in the application
    @BeforeEach
    void createData() {
        town = townRepository.save(new Town("Nantes", "44000"));
        mug = createItem("Tasse", 40, 1290, 5);
        tray = createItem("Plateau", 150, 3450, 2);
        customer = createCustomer("Durand");
    }

    @AfterEach
    void deleteData() {
        jdbcTemplate.execute(
                "TRUNCATE inventory_lines, order_lines, orders, addresses, customers, stocks, items, towns, history_entries");
    }

    @Test
    void createsAnOrderWithoutTakingTheStock() throws Exception {
        send(HttpMethod.POST, "/commandes", orderBody(mug, 5))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalPoints").value(200))
                .andExpect(jsonPath("$.totalValueCents").value(6450))
                .andExpect(jsonPath("$.updatedBy").value("anna@example.com"));

        assertThat(jdbcTemplate.queryForObject(
                        "SELECT quantity FROM stocks WHERE item_id = " + mug.getId(), Integer.class))
                .isEqualTo(5);
    }

    @Test
    void savesNothingWhenTheStockIsInsufficient() throws Exception {
        send(HttpMethod.POST, "/commandes", orderBody(mug, 6))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("Stock insuffisant : Tasse (demandé 6, disponible 5)"))
                .andExpect(jsonPath("$.fieldErrors['lines[0].quantity']").isNotEmpty());
        assertThat(count("orders") + count("order_lines")).isZero();

        int id = createOrder(customer, mug, 1);
        send(HttpMethod.PUT, "/commandes/" + id, orderBody(mug, 6)).andExpect(status().isUnprocessableContent());
        assertThat(orderService.getById(id).lines())
                .extracting(OrderLineDTO::quantity)
                .containsExactly(1);
        assertThat(orderService.getHistory(id)).hasSize(1);
    }

    @Test
    void keepsItsCopiesWhenTheAddressIsRemovedAndTheItemChanges() throws Exception {
        int id = createOrder(customer, mug, 2);
        customerService.update(
                customer.id(),
                new CustomerInputDTO(null, "Durand", "Alix", null, null, List.of(address(null, "rue Neuve"))));
        mug.setName("Mug");
        mug.setPoints(1);
        mug.setValueCents(1);
        itemRepository.save(mug);

        send(HttpMethod.GET, "/commandes/" + id, "")
                .andExpect(jsonPath("$.deliveryAddress.streetName").value("rue A"))
                .andExpect(jsonPath("$.deliveryAddress.townName").value("Nantes"))
                .andExpect(jsonPath("$.lines[0].itemName").value("Tasse"))
                .andExpect(jsonPath("$.totalPoints").value(80))
                .andExpect(jsonPath("$.totalValueCents").value(2580));
        send(HttpMethod.PUT, "/commandes/" + id, "{\"lines\": [%s, %s]}".formatted(line(mug, 1), line(tray, 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveryAddress.streetName").value("rue A"))
                .andExpect(jsonPath("$.totalPoints").value(190));
    }

    @Test
    void followsAnOrderUntilItsShipment() throws Exception {
        int id = createOrder(customer, mug, 1);
        String path = "/commandes/" + id;
        send(HttpMethod.PUT, path, "{\"comment\": \"Pour Alix\", \"lines\": [%s]}".formatted(line(tray, 1)))
                .andExpect(jsonPath("$.lines.length()").value(1))
                .andExpect(jsonPath("$.lines[0].itemName").value("Plateau"));
        send(HttpMethod.POST, path + "/expedition", "{}").andExpect(status().isConflict());
        send(HttpMethod.PUT, path + "/suivi", "{\"trackingNumber\": \"AB1\"}").andExpect(status().isConflict());

        startPreparation(id);
        send(HttpMethod.PUT, path, orderBody(mug, 1)).andExpect(status().isConflict());
        send(HttpMethod.PUT, path + "/suivi", "{\"trackingNumber\": \"AB1\"}")
                .andExpect(jsonPath("$.trackingNumber").value("AB1"));
        send(HttpMethod.POST, path + "/expedition", "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.shippedAt").isNotEmpty())
                .andExpect(jsonPath("$.trackingNumber").value("AB1"));
        send(HttpMethod.POST, path + "/expedition", "{}").andExpect(status().isConflict());
        send(HttpMethod.PUT, path + "/suivi", "{\"trackingNumber\": \"AB2\"}").andExpect(status().isOk());

        assertThat(orderService.getHistory(id))
                .extracting(HistoryEntryDTO::detail)
                .containsExactly(
                        "Numéro de suivi modifié",
                        "Statut : En préparation → Expédiée",
                        "Numéro de suivi ajouté",
                        "Statut : En attente → En préparation",
                        "Champs modifiés : commentaire, articles",
                        "Commande créée");
    }

    @Test
    void searchesByNumberNameStatusAndCustomer() throws Exception {
        CustomerDTO other = createCustomer("Petit_1");
        int first = createOrder(customer, mug, 1);
        int second = createOrder(other, tray, 1);
        startPreparation(second);

        search("")
                .andExpect(jsonPath("$.content[0].id").value(second))
                .andExpect(jsonPath("$.totalElements").value(2));
        search("search=" + first).andExpect(jsonPath("$.content[0].id").value(first));
        search("search=alix dur").andExpect(jsonPath("$.totalElements").value(1));
        search("search=PETIT")
                .andExpect(jsonPath("$.content[0].customerLastname").value("Petit_1"));
        search("search=_").andExpect(jsonPath("$.totalElements").value(1));
        search("status=PENDING").andExpect(jsonPath("$.content[0].id").value(first));
        search("status=DONE").andExpect(jsonPath("$.totalElements").value(0));
        search("customerId=" + other.id())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].totalPoints").value(150));
        search("sort=CUSTOMER&direction=ASC&size=1")
                .andExpect(jsonPath("$.content[0].customerLastname").value("Durand"))
                .andExpect(jsonPath("$.totalPages").value(2));
        search("status=LOST").andExpect(status().isBadRequest());
    }

    @Test
    void protectsCustomersAndItemsUsedByAnOrder() throws Exception {
        createOrder(customer, mug, 1);
        jdbcTemplate.update("UPDATE stocks SET quantity = 0");

        send(HttpMethod.DELETE, "/clients/" + customer.id(), "").andExpect(status().isConflict());
        mockMvc.perform(request(HttpMethod.DELETE, "/articles/" + mug.getId())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("L'article Tasse ne peut pas être supprimé : des commandes l'utilisent"));
        assertThat(count("items") + count("customers")).isEqualTo(3);
    }

    @RepeatedTest(3)
    void shipsOnlyOnceWhenAskedTwiceTogether() throws Exception {
        int id = createOrder(customer, mug, 1);
        startPreparation(id);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            CyclicBarrier start = new CyclicBarrier(2);
            Callable<Boolean> shipment = () -> {
                start.await();
                return succeeds(() -> orderService.ship(id, new ShipmentDTO(null)));
            };
            Future<Boolean> first = executor.submit(shipment);
            Future<Boolean> second = executor.submit(shipment);

            assertThat(List.of(first.get(), second.get())).containsExactlyInAnyOrder(true, false);
        }
        assertThat(orderService.getHistory(id)).hasSize(3);
    }

    @Test
    void anUpdateWaitsForAStatusChangeThenIsRefused() throws Exception {
        int id = createOrder(customer, mug, 1);

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Future<Boolean> update = transactionTemplate.execute(status -> {
                orderStatusService.moveTo(id, OrderStatus.ONGOING);
                Future<Boolean> waiting = executor.submit(() -> succeeds(() -> orderService.update(
                        id, new OrderUpdateDTO(null, "Trop tard", List.of(new OrderLineInputDTO(mug.getId(), 1))))));
                assertThatThrownBy(() -> waiting.get(300, TimeUnit.MILLISECONDS))
                        .isInstanceOf(TimeoutException.class);
                return waiting;
            });

            assertThat(update.get()).isFalse();
        }
        assertThat(orderService.getById(id).status()).isEqualTo(OrderStatus.ONGOING);
        assertThat(orderService.getById(id).comment()).isNull();
    }

    private static boolean succeeds(Runnable action) {
        try {
            action.run();
            return true;
        } catch (BusinessConflictException exception) {
            return false;
        }
    }

    private void startPreparation(int id) {
        transactionTemplate.executeWithoutResult(status -> orderStatusService.moveTo(id, OrderStatus.ONGOING));
    }

    private Item createItem(String name, int points, int valueCents, int quantity) {
        Item item = itemRepository.save(new Item(name, 1, 1, 1, 1, points, valueCents));
        stockRepository.save(new Stock(item, quantity));
        return item;
    }

    private CustomerDTO createCustomer(String lastname) {
        return customerService.create(
                new CustomerInputDTO(null, lastname, "Alix", null, null, List.of(address(null, "rue A"))));
    }

    private AddressInputDTO address(Integer id, String streetName) {
        return new AddressInputDTO(id, "1", streetName, null, null, null, town.getId());
    }

    private int createOrder(CustomerDTO owner, Item item, int quantity) {
        return orderService
                .create(new OrderCreateDTO(
                        owner.id(),
                        owner.addresses().getFirst().id(),
                        null,
                        List.of(new OrderLineInputDTO(item.getId(), quantity))))
                .id();
    }

    private String orderBody(Item item, int quantity) {
        return "{\"customerId\": %d, \"addressId\": %d, \"lines\": [%s]}"
                .formatted(customer.id(), customer.addresses().getFirst().id(), line(item, quantity));
    }

    private static String line(Item item, int quantity) {
        return "{\"itemId\": %d, \"quantity\": %d}".formatted(item.getId(), quantity);
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }

    private ResultActions search(String query) throws Exception {
        return mockMvc.perform(get("/commandes?" + query));
    }

    private ResultActions send(HttpMethod method, String path, String body) throws Exception {
        return mockMvc.perform(
                request(method, path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
