package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.models.Town;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TownRepository extends JpaRepository<Town, Integer> {

    Page<Town> findByNameStartingWithIgnoreCaseOrPostalCodeStartingWith(
            String name, String postalCode, Pageable pageable);

    Optional<Town> findByNameIgnoreCaseAndPostalCode(String name, String postalCode);
}
