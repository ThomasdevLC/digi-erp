package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.models.Order;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;

public interface OrderRepository extends JpaRepository<Order, Integer>, JpaSpecificationExecutor<Order> {

    @Override
    @EntityGraph(attributePaths = "customer")
    Page<Order> findAll(Specification<Order> specification, Pageable pageable);

    // Actions changing an order wait for one another
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Order> findLockedById(Integer id);

    boolean existsByCustomerId(Integer customerId);

    boolean existsByPackagingId(Integer packagingId);

    boolean existsByLinesItemId(Integer itemId);
}
