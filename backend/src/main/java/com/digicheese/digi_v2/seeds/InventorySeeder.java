package com.digicheese.digi_v2.seeds;

import com.digicheese.digi_v2.dtos.InventoryInputDTO;
import com.digicheese.digi_v2.dtos.InventoryLineInputDTO;
import com.digicheese.digi_v2.repositories.InventoryRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import com.digicheese.digi_v2.services.IInventoryService;
import java.util.List;
import java.util.Map;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
@Order(4)
public class InventorySeeder implements CommandLineRunner {

    private static final Map<String, Integer> GAPS =
            Map.of("Cloche en verre", 0, "Magnet comté", 1, "Torchon à carreaux", -2);

    private final InventoryRepository inventoryRepository;
    private final StockRepository stockRepository;
    private final IInventoryService inventoryService;

    public InventorySeeder(
            InventoryRepository inventoryRepository,
            StockRepository stockRepository,
            IInventoryService inventoryService) {
        this.inventoryRepository = inventoryRepository;
        this.stockRepository = stockRepository;
        this.inventoryService = inventoryService;
    }

    // Goes through the service, so that stocks and movements stay consistent with the inventory
    @Override
    public void run(String... args) {
        List<InventoryLineInputDTO> lines = stockRepository.findAllByOrderByItemNameAscIdAsc().stream()
                .filter(stock -> GAPS.containsKey(stock.getItem().getName()))
                .map(stock -> {
                    int quantity = stock.getQuantity();
                    int gap = GAPS.get(stock.getItem().getName());
                    return new InventoryLineInputDTO(stock.getItem().getId(), quantity, Math.max(0, quantity + gap));
                })
                .toList();
        if (inventoryRepository.count() == 0 && !lines.isEmpty()) {
            inventoryService.create(new InventoryInputDTO("Inventaire partiel de démonstration", lines));
        }
    }
}
