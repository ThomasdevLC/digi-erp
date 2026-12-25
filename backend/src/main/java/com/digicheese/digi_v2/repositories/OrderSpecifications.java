package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.dtos.OrderSearchDTO;
import com.digicheese.digi_v2.models.Customer;
import com.digicheese.digi_v2.models.Order;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class OrderSpecifications {

    private static final String ORDER_NUMBER = "[0-9]{1,9}";
    private static final char ESCAPE = '!';

    private OrderSpecifications() {}

    public static Specification<Order> matching(OrderSearchDTO search) {
        return (order, query, builder) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (search.status() != null) {
                conditions.add(builder.equal(order.get("status"), search.status()));
            }
            if (search.customerId() != null) {
                conditions.add(builder.equal(order.get("customer").get("id"), search.customerId()));
            }
            if (!search.search().isEmpty()) {
                String pattern = "%" + escape(search.search().toLowerCase(Locale.ROOT)) + "%";
                var customer = order.<Customer>get("customer");
                var fullName = builder.concat(
                        builder.concat(customer.get("firstname"), " "), customer.<String>get("lastname"));
                var reversedName = builder.concat(
                        builder.concat(customer.get("lastname"), " "), customer.<String>get("firstname"));
                Predicate name = builder.or(
                        builder.like(builder.lower(fullName), pattern, ESCAPE),
                        builder.like(builder.lower(reversedName), pattern, ESCAPE));
                conditions.add(
                        search.search().matches(ORDER_NUMBER)
                                ? builder.or(name, builder.equal(order.get("id"), Integer.valueOf(search.search())))
                                : name);
            }
            return builder.and(conditions.toArray(Predicate[]::new));
        };
    }

    private static String escape(String text) {
        return text.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
