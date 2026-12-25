package com.digicheese.digi_v2.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.models.Customer;
import com.digicheese.digi_v2.models.User;
import com.digicheese.digi_v2.repositories.CustomerRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import com.digicheese.digi_v2.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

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
    void seedsDemoOrdersInEveryStatus() {
        assertThat(jdbcTemplate.queryForList("SELECT status FROM orders ORDER BY id", String.class))
                .containsExactly("PENDING", "PENDING", "ONGOING", "DONE");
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
