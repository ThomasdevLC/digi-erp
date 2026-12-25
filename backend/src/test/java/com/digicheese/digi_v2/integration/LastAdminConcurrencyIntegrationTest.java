package com.digicheese.digi_v2.integration;

import static com.digicheese.digi_v2.TestDtos.fromJson;
import static org.assertj.core.api.Assertions.assertThat;

import com.digicheese.digi_v2.dtos.UserCreateDTO;
import com.digicheese.digi_v2.dtos.UserUpdateDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.services.IUserService;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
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

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            CyclicBarrier start = new CyclicBarrier(2);
            List<Future<Boolean>> results = Stream.of(first, second)
                    .map(id -> executor.submit(disable(id, start)))
                    .toList();

            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(true, false);
        } finally {
            jdbcTemplate.update("DELETE FROM user_roles WHERE user_id IN (?, ?)", first, second);
            jdbcTemplate.update("DELETE FROM users WHERE id IN (?, ?)", first, second);
            jdbcTemplate.update("UPDATE users SET active = true");
        }
    }

    private Callable<Boolean> disable(Integer id, CyclicBarrier start) {
        return () -> {
            start.await();
            try {
                userService.updateUser(id, fromJson(UserUpdateDTO.class, "{\"active\": false}"));
                return true;
            } catch (BusinessConflictException exception) {
                return false;
            }
        };
    }

    private Integer createAdmin(String email) {
        return userService
                .createUser(fromJson(UserCreateDTO.class, """
                        {"firstname": "A", "lastname": "B", "email": "%s", "password": "Secret-1", "roles": ["ADMIN"]}
                        """.formatted(email)))
                .getId();
    }
}
