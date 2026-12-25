package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.models.Packaging;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PackagingRepository extends JpaRepository<Packaging, Integer> {

    Page<Packaging> findByNameContainingIgnoreCase(String name, Pageable pageable);

    Optional<Packaging> findByNameIgnoreCase(String name);
}
