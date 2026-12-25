package com.digicheese.digi_v2.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.models.Customer;
import com.digicheese.digi_v2.models.User;
import com.digicheese.digi_v2.repositories.CustomerRepository;
import com.digicheese.digi_v2.repositories.ItemRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import com.digicheese.digi_v2.repositories.TownRepository;
import com.digicheese.digi_v2.repositories.UserRepository;
import com.digicheese.digi_v2.seeds.CustomerSeeder;
import com.digicheese.digi_v2.seeds.InventorySeeder;
import com.digicheese.digi_v2.seeds.OrderSeeder;
import com.digicheese.digi_v2.seeds.StockSeeder;
import com.digicheese.digi_v2.services.ICustomerService;
import com.digicheese.digi_v2.services.IInventoryService;
import com.digicheese.digi_v2.services.IOrderPackagingService;
import com.digicheese.digi_v2.services.IOrderService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@ActiveProfiles({"test", "dev"})
class DevProfileIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private IOrderPackagingService orderPackagingService;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private TownRepository townRepository;

    @Autowired
    private ICustomerService customerService;

    @Autowired
    private IOrderService orderService;

    @Autowired
    private IInventoryService inventoryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private StockRepository stockRepository;

    @Test
    void seedsOnlyTheDemoUsers() {
        assertThat(userRepository.findAll())
                .extracting(User::getEmail)
                .containsExactlyInAnyOrder("john@test.com", "anna@test.com", "mike@test.com");
    }

    @Test
    void seedsDemoStocks() {
        assertThat(stockRepository.count()).isEqualTo(12);
    }

    @Test
    void seedsAnInventoryWithGapsAndAnItemOutOfStock() {
        assertThat(jdbcTemplate.queryForList(
                        "SELECT item_name || ':' || (counted_quantity - expected_quantity) FROM inventory_lines",
                        String.class))
                .containsExactlyInAnyOrder("Cloche en verre:0", "Magnet comté:1", "Torchon à carreaux:-2");
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT quantity FROM stocks JOIN items ON items.id = item_id WHERE name = 'Torchon à carreaux'",
                        Integer.class))
                .isEqualTo(148);
        assertThat(jdbcTemplate.queryForList(
                        "SELECT name FROM stocks JOIN items ON items.id = item_id WHERE quantity = 0", String.class))
                .containsExactly("Livre de recettes");
    }

    // Second startup, on a database whose orders and inventories are gone but whose stocks are used
    @Test
    @Transactional
    void neverChangesTheStocksOfAnExistingDatabase() {
        jdbcTemplate.update("DELETE FROM inventory_lines");
        jdbcTemplate.update("DELETE FROM inventories");
        jdbcTemplate.update("DELETE FROM order_lines");
        jdbcTemplate.update("DELETE FROM orders");
        List<Integer> quantities = jdbcTemplate.queryForList("SELECT quantity FROM stocks ORDER BY id", Integer.class);

        StockSeeder stockSeeder = new StockSeeder(itemRepository, stockRepository);
        CustomerSeeder customerSeeder = new CustomerSeeder(customerRepository, townRepository);
        stockSeeder.run();
        customerSeeder.run();
        new OrderSeeder(
                        stockSeeder,
                        customerSeeder,
                        customerRepository,
                        stockRepository,
                        customerService,
                        orderService,
                        orderPackagingService)
                .run();
        new InventorySeeder(stockSeeder, stockRepository, inventoryService).run();

        assertThat(jdbcTemplate.queryForList("SELECT quantity FROM stocks ORDER BY id", Integer.class))
                .isEqualTo(quantities);
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT (SELECT count(*) FROM orders) + (SELECT count(*) FROM inventories)", Integer.class))
                .isZero();
        assertThat(customerRepository.count()).isEqualTo(4);
    }

    @Test
    void seedsDemoOrdersInEveryStatus() {
        assertThat(jdbcTemplate.queryForList("SELECT status FROM orders ORDER BY id", String.class))
                .containsExactly("PENDING", "PENDING", "ONGOING", "DONE", "PENDING");
        assertThat(jdbcTemplate.queryForList("SELECT status FROM orders WHERE packaging_id IS NOT NULL", String.class))
                .containsExactlyInAnyOrder("ONGOING", "DONE");
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT quantity FROM stocks JOIN items ON items.id = item_id WHERE name = 'Tasse à fromage'",
                        Integer.class))
                .isEqualTo(118);
        assertThatThrownBy(() -> orderPackagingService.calculate(jdbcTemplate.queryForObject(
                        "SELECT id FROM orders WHERE comment = 'Aucun emballage possible'", Integer.class)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void seedsDemoCustomersWithFictitiousEmails() {
        assertThat(customerRepository.findAll())
                .hasSize(4)
                .extracting(Customer::getEmail)
                .allMatch(email -> email == null || email.endsWith("@example.com"));
    }

    @Test
    void opensTheApiDocumentation() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("API Digicheese"))
                .andExpect(jsonPath("$.paths['/utilisateurs'].get.summary").value("Retourne tous les utilisateurs"));
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
