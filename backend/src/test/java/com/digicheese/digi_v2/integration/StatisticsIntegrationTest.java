package com.digicheese.digi_v2.integration;

import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.repositories.ItemRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
@WithMockUser(roles = "ADMIN")
class StatisticsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void returnsZerosAndNoDelayWithoutAnyOrder() throws Exception {
        activity("2026-01-01", "2026-01-31")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdOrders").value(0))
                .andExpect(jsonPath("$.shippedOrders").value(0))
                .andExpect(jsonPath("$.averageDelaySeconds").isEmpty())
                .andExpect(jsonPath("$.shippedPoints").value(0))
                .andExpect(jsonPath("$.shippedValueCents").value(0))
                .andExpect(jsonPath("$.shippingCents").value(0))
                .andExpect(jsonPath("$.topItems.length()").value(0));
        mockMvc.perform(get("/indicateurs/etat-actuel"))
                .andExpect(jsonPath("$.pendingOrders").value(0))
                .andExpect(jsonPath("$.ongoingOrders").value(0))
                .andExpect(jsonPath("$.outOfStockItems.length()").value(0));
    }

    @Test
    void addsUpTheShippedOrdersOfThePeriod() throws Exception {
        int mug = createItem("Tasse", 0);
        int tray = createItem("Plateau", 3);
        int first = createOrder("2026-01-10T10:00:00Z", "2026-01-10T12:00:00Z", 790);
        addLine(first, mug, 2, 40, 1000);
        addLine(first, tray, 1, 100, 3000);
        int second = createOrder("2025-12-20T10:00:00Z", "2026-01-20T14:00:00Z", 990);
        addLine(second, mug, 3, 50, 1100);
        // Not shipped, or shipped outside the period
        addLine(createOrder("2026-01-12T10:00:00Z", null, null), tray, 50, 1, 1);
        addLine(createOrder("2026-01-31T10:00:00Z", "2026-02-02T10:00:00Z", 5000), tray, 50, 1, 1);

        long delays = 2 * 3600 + 31 * 24 * 3600 + 4 * 3600;
        activity("2026-01-01", "2026-01-31")
                .andExpect(jsonPath("$.createdOrders").value(3))
                .andExpect(jsonPath("$.shippedOrders").value(2))
                .andExpect(jsonPath("$.averageDelaySeconds").value(delays / 2))
                .andExpect(jsonPath("$.shippedPoints").value(2 * 40 + 100 + 3 * 50))
                .andExpect(jsonPath("$.shippedValueCents").value(2 * 1000 + 3000 + 3 * 1100))
                .andExpect(jsonPath("$.shippingCents").value(1780))
                .andExpect(jsonPath("$.topItems.length()").value(2))
                .andExpect(jsonPath("$.topItems[0].itemName").value("Tasse"))
                .andExpect(jsonPath("$.topItems[0].quantity").value(5))
                .andExpect(jsonPath("$.topItems[1].quantity").value(1));
        mockMvc.perform(get("/indicateurs/etat-actuel"))
                .andExpect(jsonPath("$.pendingOrders").value(1))
                .andExpect(jsonPath("$.ongoingOrders").value(0))
                .andExpect(jsonPath("$.outOfStockItems[0]").value("Tasse"))
                .andExpect(jsonPath("$.outOfStockItems.length()").value(1));
    }

    @Test
    void keepsTheTenMostShippedItemsWithoutOverflow() throws Exception {
        int order = createOrder("2026-01-10T10:00:00Z", "2026-01-10T12:00:00Z", 790);
        for (int i = 1; i <= 11; i++) {
            addLine(order, createItem("Article " + i, 1), 100_000 + i, 2_000_000_000, 2_000_000_000);
        }

        long total = 2_000_000_000L * (11 * 100_000 + 66);
        activity("2026-01-10", "2026-01-10")
                .andExpect(jsonPath("$.shippedPoints").value(total))
                .andExpect(jsonPath("$.shippedValueCents").value(total))
                .andExpect(jsonPath("$.topItems.length()").value(10))
                .andExpect(jsonPath("$.topItems[0].itemName").value("Article 11"))
                .andExpect(jsonPath("$.topItems[9].itemName").value("Article 2"));
    }

    @Test
    void countsOrdersAndParcelsByMonthWithoutSkippingEmptyMonths() throws Exception {
        int first = createOrder("2025-12-31T22:59:59Z", "2025-12-31T23:00:00Z", 790);
        createOrder("2026-01-10T10:00:00Z", "2026-03-31T21:59:59Z", 990);
        createOrder("2026-02-27T10:00:00Z", "2026-03-31T22:00:00Z", 5000);
        createOrder("2026-03-02T10:00:00Z", null, null);
        // Two parcels in the same packaging, renamed since
        jdbcTemplate.update("UPDATE packagings SET name = 'Carton'"
                + " WHERE id = (SELECT packaging_id FROM orders WHERE id = " + first + ")");
        jdbcTemplate.update("UPDATE orders SET total_weight_grams = 700,"
                + " packaging_id = (SELECT packaging_id FROM orders WHERE id = " + first + ")"
                + " WHERE shipping_cents = 990");

        mockMvc.perform(get("/statistiques/colis?start=2025-11-15&end=2026-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.months[*].month")
                        .value(contains("2025-11", "2025-12", "2026-01", "2026-02", "2026-03")))
                .andExpect(jsonPath("$.months[*].createdOrders").value(contains(0, 1, 1, 1, 1)))
                .andExpect(jsonPath("$.months[*].shippedOrders").value(contains(0, 0, 1, 0, 1)))
                .andExpect(jsonPath("$.packagings.length()").value(1))
                .andExpect(jsonPath("$.packagings[0].packagingName").value("Carton"))
                .andExpect(jsonPath("$.packagings[0].parcels").value(2))
                .andExpect(jsonPath("$.totalWeightGrams").value(701))
                .andExpect(jsonPath("$.shippingCents").value(1780));
        mockMvc.perform(get("/statistiques/colis?start=2024-02-01&end=2024-02-29"))
                .andExpect(jsonPath("$.months.length()").value(1))
                .andExpect(jsonPath("$.packagings.length()").value(0))
                .andExpect(jsonPath("$.totalWeightGrams").value(0));
        mockMvc.perform(get("/statistiques/colis?start=2026-02-01&end=2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.end").isNotEmpty());
    }

    // Midnight in Paris: 23:00 UTC in winter, 22:00 UTC in summer
    @ParameterizedTest
    @CsvSource({
        "2026-01-14T22:59:59.999999Z, 0",
        "2026-01-14T23:00:00Z, 1",
        "2026-01-15T22:59:59.999999Z, 1",
        "2026-01-15T23:00:00Z, 0"
    })
    void includesBothDaysUntilMidnightInParis(String instant, int expected) throws Exception {
        createOrder(instant, instant, 100);

        activity("2026-01-15", "2026-01-15")
                .andExpect(jsonPath("$.createdOrders").value(expected))
                .andExpect(jsonPath("$.shippedOrders").value(expected));
    }

    // 29 March 2026 lasts 23 hours, 25 October 2026 lasts 25 hours
    @ParameterizedTest
    @CsvSource({
        "2026-03-29, 2026-03-28T22:59:59Z, 0",
        "2026-03-29, 2026-03-28T23:00:00Z, 1",
        "2026-03-29, 2026-03-29T21:59:59Z, 1",
        "2026-03-29, 2026-03-29T22:00:00Z, 0",
        "2026-10-25, 2026-10-24T21:59:59Z, 0",
        "2026-10-25, 2026-10-24T22:00:00Z, 1",
        "2026-10-25, 2026-10-25T22:59:59Z, 1",
        "2026-10-25, 2026-10-25T23:00:00Z, 0"
    })
    void followsTheClockChanges(String day, String instant, int expected) throws Exception {
        createOrder(instant, instant, 100);

        activity(day, day).andExpect(jsonPath("$.shippedOrders").value(expected));
    }

    @ParameterizedTest
    @CsvSource({
        "2026-01-31, 2026-01-30, end",
        "'', 2026-01-31, start",
        "2026-01-01, '', end",
        "2026-02-30, 2026-03-01, start",
        "01/01/2026, 2026-03-01, start",
        "2021-01-01, 2026-01-01, end",
        "+999999999-01-01, +999999999-12-31, start",
        "0001-01-01, 0001-01-02, start"
    })
    void refusesInvalidPeriods(String start, String end, String field) throws Exception {
        activity(start, end)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors." + field).isNotEmpty());
    }

    @Test
    void requiresBothDatesAndAcceptsExactlyFiveYears() throws Exception {
        mockMvc.perform(get("/indicateurs/activite"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.start").value("La date de début est obligatoire"))
                .andExpect(jsonPath("$.fieldErrors.end").value("La date de fin est obligatoire"));
        activity("2021-01-01", "2025-12-31").andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"OP_COLIS", "OP_STOCK"})
    void isRestrictedToAdministrators(String role) throws Exception {
        mockMvc.perform(get("/indicateurs/activite?start=2026-01-01&end=2026-01-31")
                        .with(user("someone").roles(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/indicateurs/etat-actuel").with(user("someone").roles(role)))
                .andExpect(status().isForbidden());
    }

    private ResultActions activity(String start, String end) throws Exception {
        return mockMvc.perform(
                get("/indicateurs/activite").param("start", start).param("end", end));
    }

    private int createItem(String name, int quantity) {
        Item item = itemRepository.save(new Item(name, 1, 1, 1, 1, 1, 1));
        stockRepository.saveAndFlush(new Stock(item, quantity));
        return item.getId();
    }

    // Written directly in the database: the application only creates orders at the current time
    private int createOrder(String createdAt, String shippedAt, Integer shippingCents) {
        Integer customerId = jdbcTemplate.queryForObject(
                "INSERT INTO customers (lastname, firstname) VALUES ('Durand', 'Alix') RETURNING id", Integer.class);
        String status = shippedAt == null ? "PENDING" : "DONE";
        Integer packagingId = shippedAt == null
                ? null
                : jdbcTemplate.queryForObject(
                        "INSERT INTO packagings (name, length_mm, width_mm, height_mm, weight_grams)"
                                + " VALUES (gen_random_uuid(), 1, 1, 1, 1) RETURNING id",
                        Integer.class);
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO orders (customer_id, status, street_number, street_name, town_name, postal_code,
                                    created_at, processed_at, shipped_at, updated_by, updated_at, packaging_id,
                                    packaging_name, packaging_length_mm, packaging_width_mm, packaging_height_mm,
                                    packaging_weight_grams, items_volume_mm3, fill_rate_percent, total_weight_grams,
                                    shipping_fee_label, shipping_cents)
                SELECT ?, ?, '1', 'rue A', 'Nantes', '44000', ?, shipped, shipped, 'test', now(), packaging,
                       CASE WHEN packaging IS NOT NULL THEN 'Carton' END, one, one, one, one, one, one, one,
                       CASE WHEN packaging IS NOT NULL THEN 'Tarif' END, cents
                FROM (SELECT ?::timestamptz AS shipped, ?::integer AS packaging, ?::integer AS cents) AS data,
                     LATERAL (SELECT CASE WHEN packaging IS NOT NULL THEN 1 END AS one) AS copy
                RETURNING id
                """,
                Integer.class,
                customerId,
                status,
                toTimestamp(createdAt),
                toTimestamp(shippedAt),
                packagingId,
                shippingCents);
    }

    private static OffsetDateTime toTimestamp(String instant) {
        return instant == null ? null : Instant.parse(instant).atOffset(ZoneOffset.UTC);
    }

    private void addLine(int orderId, int itemId, int quantity, int points, int valueCents) {
        jdbcTemplate.update(
                "INSERT INTO order_lines (order_id, item_id, quantity, item_name, points, value_cents)"
                        + " VALUES (?, ?, ?, 'Ancien nom', ?, ?)",
                orderId,
                itemId,
                quantity,
                points,
                valueCents);
    }
}
