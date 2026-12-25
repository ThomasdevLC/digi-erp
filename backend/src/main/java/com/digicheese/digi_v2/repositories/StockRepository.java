package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.models.Stock;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface StockRepository extends JpaRepository<Stock, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Stock> findLockedByItemId(Integer itemId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Stock> findLockedById(Integer id);

    // Always locked in the same order: two orders sharing items wait for one another instead of blocking each other
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT stock FROM Stock stock WHERE stock.item.id IN :itemIds ORDER BY stock.item.id")
    List<Stock> findLockedByItemIdIn(Collection<Integer> itemIds);

    @EntityGraph(attributePaths = "item")
    List<Stock> findByItemIdIn(Collection<Integer> itemIds);

    @EntityGraph(attributePaths = "item")
    List<Stock> findAllByOrderByItemNameAscIdAsc();

    @EntityGraph(attributePaths = "item")
    List<Stock> findByQuantityOrderByItemNameAscIdAsc(int quantity);

    @EntityGraph(attributePaths = "item")
    List<Stock> findByQuantityBetweenOrderByItemNameAscIdAsc(int min, int max);

    @EntityGraph(attributePaths = "item")
    Page<Stock> findByItemNameContainingIgnoreCase(String name, Pageable pageable);
}
