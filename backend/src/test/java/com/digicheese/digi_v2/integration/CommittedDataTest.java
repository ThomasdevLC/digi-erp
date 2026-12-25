package com.digicheese.digi_v2.integration;

import com.digicheese.digi_v2.ApiTest;
import com.digicheese.digi_v2.dtos.AddressInputDTO;
import com.digicheese.digi_v2.dtos.CustomerDTO;
import com.digicheese.digi_v2.dtos.CustomerInputDTO;
import com.digicheese.digi_v2.dtos.OrderCreateDTO;
import com.digicheese.digi_v2.dtos.OrderLineInputDTO;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.models.Town;
import com.digicheese.digi_v2.repositories.ItemRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import com.digicheese.digi_v2.repositories.TownRepository;
import com.digicheese.digi_v2.services.ICustomerService;
import com.digicheese.digi_v2.services.IOrderService;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

// Committed data, deleted after each test: every action runs in its own transaction, as in the application
@IntegrationTest
abstract class CommittedDataTest extends ApiTest {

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
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void deleteData() {
        jdbcTemplate.execute("TRUNCATE inventory_lines, inventories, order_lines, orders, addresses, customers, stocks,"
                + " items, towns, packagings, shipping_fees, history_entries");
        jdbcTemplate.update("UPDATE settings SET value = 85 WHERE code = 'PACKAGING_FILL_RATE'");
        jdbcTemplate.update("UPDATE settings SET value = 10 WHERE code = 'STOCK_ALERT_THRESHOLD'");
    }

    protected Stock createStock(Item item, int quantity) {
        return stockRepository.save(new Stock(itemRepository.save(item), quantity));
    }

    protected CustomerDTO createCustomer(String lastname, String firstname, String email) {
        Town town = townRepository
                .findByNameIgnoreCaseAndPostalCode("Nantes", "44000")
                .orElseGet(() -> townRepository.save(new Town("Nantes", "44000")));
        return customerService.create(new CustomerInputDTO(
                null,
                lastname,
                firstname,
                email,
                null,
                List.of(new AddressInputDTO(null, "12 bis", "rue A", null, null, null, town.getId()))));
    }

    protected int createOrder(CustomerDTO customer, String comment, OrderLineInputDTO... lines) {
        Integer addressId = customer.addresses().getFirst().id();
        return orderService
                .create(new OrderCreateDTO(customer.id(), addressId, comment, List.of(lines)))
                .id();
    }

    protected static OrderLineInputDTO line(Item item, int quantity) {
        return new OrderLineInputDTO(item.getId(), quantity);
    }

    protected int quantity(Item item) {
        return jdbcTemplate.queryForObject(
                "SELECT quantity FROM stocks WHERE item_id = " + item.getId(), Integer.class);
    }

    protected int count(String table) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }
}
