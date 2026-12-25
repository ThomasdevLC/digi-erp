package com.digicheese.digi_v2.integration;

import static com.digicheese.digi_v2.integration.Concurrency.runTogether;
import static com.digicheese.digi_v2.integration.Concurrency.succeeds;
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
import com.digicheese.digi_v2.dtos.OrderLineDTO;
import com.digicheese.digi_v2.dtos.OrderUpdateDTO;
import com.digicheese.digi_v2.dtos.ShipmentDTO;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.OrderStatus;
import com.digicheese.digi_v2.repositories.ItemRepository;
import com.digicheese.digi_v2.services.ICustomerService;
import com.digicheese.digi_v2.services.IOrderService;
import com.digicheese.digi_v2.services.IOrderStatusService;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

@WithMockUser(username = "anna@example.com", roles = "OP_COLIS")
class OrderIntegrationTest extends CommittedDataTest {

    @Autowired
    private ItemRepository itemRepository;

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

    private Item mug;
    private Item tray;
    private CustomerDTO customer;

    @BeforeEach
    void createData() {
        mug = createItem("Tasse", 40, 1290, 5);
        tray = createItem("Plateau", 150, 3450, 2);
        customer = createCustomer("Durand", "Alix", null);
    }

    @Test
    void createsAnOrderWithoutTakingTheStock() throws Exception {
        send(HttpMethod.POST, "/commandes", orderBody(mug, 5))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalPoints").value(200))
                .andExpect(jsonPath("$.totalValueCents").value(6450))
                .andExpect(jsonPath("$.updatedBy").value("anna@example.com"));

        assertThat(quantity(mug)).isEqualTo(5);
    }

    @Test
    void savesNothingWhenTheStockIsInsufficient() throws Exception {
        send(HttpMethod.POST, "/commandes", orderBody(mug, 6))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("Stock insuffisant : Tasse (demandé 6, disponible 5)"))
                .andExpect(jsonPath("$.fieldErrors['lines[0].quantity']").isNotEmpty());
        assertThat(count("orders") + count("order_lines")).isZero();

        int id = createOrder(customer, null, line(mug, 1));
        send(HttpMethod.PUT, "/commandes/" + id, orderBody(mug, 6)).andExpect(status().isUnprocessableContent());
        assertThat(orderService.getById(id).lines())
                .extracting(OrderLineDTO::quantity)
                .containsExactly(1);
        assertThat(orderService.getHistory(id)).hasSize(1);
    }

    @Test
    void keepsItsCopiesWhenTheAddressIsRemovedAndTheItemChanges() throws Exception {
        int id = createOrder(customer, null, line(mug, 2));
        int townId = customer.addresses().getFirst().townId();
        customerService.update(
                customer.id(),
                new CustomerInputDTO(
                        null,
                        "Durand",
                        "Alix",
                        null,
                        null,
                        List.of(new AddressInputDTO(null, "1", "rue Neuve", null, null, null, townId))));
        mug.setName("Mug");
        mug.setPoints(1);
        mug.setValueCents(1);
        itemRepository.save(mug);

        send(HttpMethod.GET, "/commandes/" + id)
                .andExpect(jsonPath("$.deliveryAddress.streetName").value("rue A"))
                .andExpect(jsonPath("$.deliveryAddress.townName").value("Nantes"))
                .andExpect(jsonPath("$.lines[0].itemName").value("Tasse"))
                .andExpect(jsonPath("$.totalPoints").value(80))
                .andExpect(jsonPath("$.totalValueCents").value(2580));
        send(HttpMethod.PUT, "/commandes/" + id, "{\"lines\": [%s, %s]}".formatted(lineBody(mug, 1), lineBody(tray, 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveryAddress.streetName").value("rue A"))
                .andExpect(jsonPath("$.totalPoints").value(190));
    }

    @Test
    void followsAnOrderUntilItsShipment() throws Exception {
        int id = createOrder(customer, null, line(mug, 1));
        String path = "/commandes/" + id;
        send(HttpMethod.PUT, path, "{\"comment\": \"Pour Alix\", \"lines\": [%s]}".formatted(lineBody(tray, 1)))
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
        CustomerDTO other = createCustomer("Petit_1", "Alix", null);
        int first = createOrder(customer, null, line(mug, 1));
        int second = createOrder(other, null, line(tray, 1));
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
        createOrder(customer, null, line(mug, 1));
        jdbcTemplate.update("UPDATE stocks SET quantity = 0");

        send(HttpMethod.DELETE, "/clients/" + customer.id()).andExpect(status().isConflict());
        perform(request(HttpMethod.DELETE, "/articles/" + mug.getId())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("L'article Tasse ne peut pas être supprimé : des commandes l'utilisent"));
        assertThat(count("items") + count("customers")).isEqualTo(3);
    }

    @RepeatedTest(3)
    void shipsOnlyOnceWhenAskedTwiceTogether() throws Exception {
        int id = createOrder(customer, null, line(mug, 1));
        startPreparation(id);

        Runnable shipment = () -> orderService.ship(id, new ShipmentDTO(null));
        assertThat(runTogether(shipment, shipment)).containsExactlyInAnyOrder(true, false);
        assertThat(orderService.getHistory(id)).hasSize(3);
    }

    @Test
    void anUpdateWaitsForAStatusChangeThenIsRefused() throws Exception {
        int id = createOrder(customer, null, line(mug, 1));

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Future<Boolean> update = transactionTemplate.execute(status -> {
                orderStatusService.moveTo(id, OrderStatus.ONGOING);
                Future<Boolean> waiting = executor.submit(() -> succeeds(() ->
                        orderService.update(id, new OrderUpdateDTO(null, "Trop tard", List.of(line(mug, 1))))));
                assertThatThrownBy(() -> waiting.get(300, TimeUnit.MILLISECONDS))
                        .isInstanceOf(TimeoutException.class);
                return waiting;
            });

            assertThat(update.get()).isFalse();
        }
        assertThat(orderService.getById(id).status()).isEqualTo(OrderStatus.ONGOING);
        assertThat(orderService.getById(id).comment()).isNull();
    }

    private void startPreparation(int id) {
        transactionTemplate.executeWithoutResult(status -> orderStatusService.moveTo(id, OrderStatus.ONGOING));
    }

    private Item createItem(String name, int points, int valueCents, int quantity) {
        return createStock(new Item(name, 1, 1, 1, 1, points, valueCents), quantity)
                .getItem();
    }

    private String orderBody(Item item, int quantity) {
        return "{\"customerId\": %d, \"addressId\": %d, \"lines\": [%s]}"
                .formatted(customer.id(), customer.addresses().getFirst().id(), lineBody(item, quantity));
    }

    private static String lineBody(Item item, int quantity) {
        return "{\"itemId\": %d, \"quantity\": %d}".formatted(item.getId(), quantity);
    }

    private ResultActions search(String query) throws Exception {
        return perform(get("/commandes?" + query));
    }
}
