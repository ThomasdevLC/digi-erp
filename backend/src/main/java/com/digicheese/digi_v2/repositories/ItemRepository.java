package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.models.Item;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemRepository extends JpaRepository<Item, Integer> {

    Page<Item> findByNameContainingIgnoreCase(String name, Pageable pageable);

    Optional<Item> findByNameIgnoreCase(String name);
}
