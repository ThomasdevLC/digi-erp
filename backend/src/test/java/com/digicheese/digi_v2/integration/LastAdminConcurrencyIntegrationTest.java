package com.digicheese.digi_v2.integration;

import static com.digicheese.digi_v2.TestData.fromJson;
import static com.digicheese.digi_v2.integration.Concurrency.runTogether;
import static org.assertj.core.api.Assertions.assertThat;

import com.digicheese.digi_v2.dtos.UserCreateDTO;
import com.digicheese.digi_v2.dtos.UserUpdateDTO;
import com.digicheese.digi_v2.services.IUserService;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class LastAdminConcurrencyIntegrationTest {

    @Autowired
    private IUserService userService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @RepeatedTest(5)
    void keepsOneAdminWhenTheLastTwoAreDisabledTogether() throws Exception {
        Integer first = createAdmin("first@example.com");
        Integer second = createAdmin("second@example.com");
        jdbcTemplate.update("UPDATE users SET active = false WHERE id NOT IN (?, ?)", first, second);

        try {
            assertThat(runTogether(() -> disable(first), () -> disable(second))).containsExactlyInAnyOrder(true, false);
        } finally {
            jdbcTemplate.update("DELETE FROM user_roles WHERE user_id IN (?, ?)", first, second);
            jdbcTemplate.update("DELETE FROM users WHERE id IN (?, ?)", first, second);
            jdbcTemplate.update("UPDATE users SET active = true");
        }
    }

    private void disable(Integer id) {
        userService.updateUser(id, fromJson(UserUpdateDTO.class, "{\"active\": false}"));
    }

    private Integer createAdmin(String email) {
        return userService
                .createUser(fromJson(UserCreateDTO.class, """
                        {"firstname": "A", "lastname": "B", "email": "%s", "password": "Secret-1", "roles": ["ADMIN"]}
                        """.formatted(email)))
                .id();
    }
}
