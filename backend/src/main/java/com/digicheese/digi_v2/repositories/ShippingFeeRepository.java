package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.models.ShippingFee;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShippingFeeRepository extends JpaRepository<ShippingFee, Integer> {

    Page<ShippingFee> findByLabelContainingIgnoreCase(String label, Pageable pageable);

    Optional<ShippingFee> findByMaxWeightGrams(int maxWeightGrams);

    Optional<ShippingFee> findFirstByMaxWeightGramsGreaterThanEqualOrderByMaxWeightGrams(int weightGrams);
}
