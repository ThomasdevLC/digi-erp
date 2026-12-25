package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.models.Stock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockRepository extends JpaRepository<Stock, Integer> {

    @EntityGraph(attributePaths = "item")
    Page<Stock> findByItemNameContainingIgnoreCase(String name, Pageable pageable);
}
