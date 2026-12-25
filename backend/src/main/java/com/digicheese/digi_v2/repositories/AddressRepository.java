package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.models.Address;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AddressRepository extends JpaRepository<Address, Integer> {

    boolean existsByTownId(Integer townId);
}
