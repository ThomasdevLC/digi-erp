package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.dtos.InventorySummaryDTO;
import com.digicheese.digi_v2.models.Inventory;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface InventoryRepository extends JpaRepository<Inventory, Integer> {

    @EntityGraph(attributePaths = "lines")
    Optional<Inventory> findWithLinesById(Integer id);

    // Counts the lines in the database instead of loading them
    @Query(value = """
                    SELECT new com.digicheese.digi_v2.dtos.InventorySummaryDTO(
                        inventory.id, inventory.createdAt, inventory.author, inventory.comment, COUNT(line),
                        SUM(CASE WHEN line.countedQuantity <> line.expectedQuantity THEN 1 ELSE 0 END))
                    FROM Inventory inventory JOIN inventory.lines line
                    GROUP BY inventory.id, inventory.createdAt, inventory.author, inventory.comment
                    ORDER BY inventory.id DESC
                    """, countQuery = "SELECT COUNT(inventory) FROM Inventory inventory")
    Page<InventorySummaryDTO> findSummaries(Pageable pageable);
}
