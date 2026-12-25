package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.models.Stock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface StockRepository extends JpaRepository<Stock, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Stock> findLockedByItemId(Integer itemId);

    @EntityGraph(attributePaths = "item")
    Page<Stock> findByItemNameContainingIgnoreCase(String name, Pageable pageable);
}
