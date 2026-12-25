package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.models.Item;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemRepository extends JpaRepository<Item, Integer> {}
