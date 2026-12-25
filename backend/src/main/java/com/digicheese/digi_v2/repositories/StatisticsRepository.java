package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.dtos.PackagingUsageDTO;
import com.digicheese.digi_v2.dtos.TopItemDTO;
import com.digicheese.digi_v2.models.Order;
import com.digicheese.digi_v2.models.OrderStatus;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

// Figures calculated by the database, without loading any order. The end of a period is always excluded.
public interface StatisticsRepository extends Repository<Order, Integer> {

    @Query("SELECT COUNT(o) FROM CustomerOrder o WHERE o.createdAt >= :start AND o.createdAt < :end")
    long countCreated(Instant start, Instant end);

    @Query("SELECT COUNT(o) FROM CustomerOrder o WHERE o.status = :status")
    long countByStatus(OrderStatus status);

    @Query(nativeQuery = true, value = """
                    SELECT count(*) AS "orders",
                           round(avg(extract(epoch FROM shipped_at - created_at)))::bigint AS "averageDelaySeconds",
                           coalesce(sum(shipping_cents), 0)::bigint AS "shippingCents",
                           coalesce(sum(total_weight_grams), 0)::bigint AS "totalWeightGrams"
                    FROM orders
                    WHERE shipped_at >= :start AND shipped_at < :end
                    """)
    ShipmentTotals findShipmentTotals(Instant start, Instant end);

    @Query(nativeQuery = true, value = """
                    SELECT coalesce(sum(line.quantity::bigint * line.points), 0)::bigint AS "points",
                           coalesce(sum(line.quantity::bigint * line.value_cents), 0)::bigint AS "valueCents"
                    FROM order_lines line JOIN orders ON orders.id = line.order_id
                    WHERE orders.shipped_at >= :start AND orders.shipped_at < :end
                    """)
    ItemTotals findShippedItemTotals(Instant start, Instant end);

    @Query("""
            SELECT new com.digicheese.digi_v2.dtos.TopItemDTO(item.id, item.name, SUM(line.quantity))
            FROM OrderLine line JOIN line.item item JOIN line.order o
            WHERE o.shippedAt >= :start AND o.shippedAt < :end
            GROUP BY item.id, item.name
            ORDER BY SUM(line.quantity) DESC, item.name, item.id
            """)
    List<TopItemDTO> findTopItems(Instant start, Instant end, Pageable pageable);

    @Query("SELECT item.name FROM Stock stock JOIN stock.item item WHERE stock.quantity = 0 ORDER BY item.name")
    List<String> findOutOfStockItems();

    // Months without any order are absent
    @Query(nativeQuery = true, value = """
                    SELECT to_char(created_at AT TIME ZONE 'Europe/Paris', 'YYYY-MM') AS "month", count(*) AS "orders"
                    FROM orders
                    WHERE created_at >= :start AND created_at < :end
                    GROUP BY 1
                    """)
    List<MonthlyOrders> countCreatedByMonth(Instant start, Instant end);

    @Query(nativeQuery = true, value = """
                    SELECT to_char(shipped_at AT TIME ZONE 'Europe/Paris', 'YYYY-MM') AS "month", count(*) AS "orders"
                    FROM orders
                    WHERE shipped_at >= :start AND shipped_at < :end
                    GROUP BY 1
                    """)
    List<MonthlyOrders> countShippedByMonth(Instant start, Instant end);

    @Query("""
            SELECT new com.digicheese.digi_v2.dtos.PackagingUsageDTO(packaging.name, COUNT(o))
            FROM CustomerOrder o LEFT JOIN o.packaging packaging
            WHERE o.shippedAt >= :start AND o.shippedAt < :end
            GROUP BY packaging.id, packaging.name
            ORDER BY COUNT(o) DESC, packaging.name
            """)
    List<PackagingUsageDTO> countShippedByPackaging(Instant start, Instant end);

    interface MonthlyOrders {

        String getMonth();

        long getOrders();
    }

    interface ShipmentTotals {

        long getOrders();

        // Null when nothing was shipped
        Long getAverageDelaySeconds();

        long getShippingCents();

        long getTotalWeightGrams();
    }

    interface ItemTotals {

        long getPoints();

        long getValueCents();
    }
}
