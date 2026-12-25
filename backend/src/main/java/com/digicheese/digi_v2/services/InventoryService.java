package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.InventoryDTO;
import com.digicheese.digi_v2.dtos.InventoryInputDTO;
import com.digicheese.digi_v2.dtos.InventoryLineInputDTO;
import com.digicheese.digi_v2.dtos.InventorySummaryDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PaginationDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.mappers.InventoryMapper;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Inventory;
import com.digicheese.digi_v2.models.InventoryLine;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.repositories.InventoryRepository;
import com.digicheese.digi_v2.repositories.ItemRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class InventoryService implements IInventoryService {

    private final InventoryRepository inventoryRepository;
    private final StockRepository stockRepository;
    private final ItemRepository itemRepository;
    private final IHistoryService historyService;

    public InventoryService(
            InventoryRepository inventoryRepository,
            StockRepository stockRepository,
            ItemRepository itemRepository,
            IHistoryService historyService) {
        this.inventoryRepository = inventoryRepository;
        this.stockRepository = stockRepository;
        this.itemRepository = itemRepository;
        this.historyService = historyService;
    }

    @Override
    public PageDTO<InventorySummaryDTO> getAll(PaginationDTO pagination) {
        return PageDTO.of(
                inventoryRepository.findSummaries(PageRequest.of(pagination.page(), pagination.size())),
                Function.identity());
    }

    @Override
    public InventoryDTO getById(Integer id) {
        return inventoryRepository
                .findWithLinesById(id)
                .map(InventoryMapper::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun inventaire avec le numéro " + id));
    }

    // Only the counted items are read and changed
    @Override
    @Transactional
    public InventoryDTO create(InventoryInputDTO input) {
        Set<Integer> itemIds =
                input.lines().stream().map(InventoryLineInputDTO::itemId).collect(Collectors.toSet());
        // Same locks, in the same order, as the validation of a packaging
        Map<Integer, Stock> stocks = stockRepository.findLockedByItemIdIn(itemIds).stream()
                .collect(Collectors.toMap(stock -> stock.getItem().getId(), Function.identity()));
        checkItems(input.lines(), stocks);
        checkExpectedQuantities(input.lines(), stocks);

        // Loads every item at once instead of one by one
        itemRepository.findAllById(itemIds);
        Inventory inventory = new Inventory(input.comment());
        for (InventoryLineInputDTO line : input.lines()) {
            inventory
                    .getLines()
                    .add(new InventoryLine(
                            inventory,
                            stocks.get(line.itemId()).getItem(),
                            line.expectedQuantity(),
                            line.countedQuantity()));
        }
        inventoryRepository.save(inventory);

        for (InventoryLineInputDTO line : input.lines()) {
            Stock stock = stocks.get(line.itemId());
            stock.adjustTo(line.countedQuantity());
            historyService.record(
                    HistoryType.STOCK,
                    stock.getId(),
                    HistoryAction.UPDATED,
                    "Inventaire " + inventory.getId() + " : " + line.expectedQuantity() + " → "
                            + line.countedQuantity());
        }
        return InventoryMapper.toDTO(inventory);
    }

    private static void checkItems(List<InventoryLineInputDTO> lines, Map<Integer, Stock> stocks) {
        Map<String, String> errors = new LinkedHashMap<>();
        Set<Integer> countedIds = new HashSet<>();
        for (int i = 0; i < lines.size(); i++) {
            Integer itemId = lines.get(i).itemId();
            if (!stocks.containsKey(itemId)) {
                errors.put("lines[" + i + "].itemId", "Article inconnu");
            } else if (!countedIds.add(itemId)) {
                errors.put("lines[" + i + "].itemId", "Article compté plusieurs fois");
            }
        }
        if (!errors.isEmpty()) {
            throw new BusinessRuleException(
                    "Des articles de l'inventaire sont inconnus ou comptés plusieurs fois", errors);
        }
    }

    // Reports every changed stock at once
    private static void checkExpectedQuantities(List<InventoryLineInputDTO> lines, Map<Integer, Stock> stocks) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (int i = 0; i < lines.size(); i++) {
            int quantity = stocks.get(lines.get(i).itemId()).getQuantity();
            if (quantity != lines.get(i).expectedQuantity()) {
                errors.put("lines[" + i + "].expectedQuantity", StockService.describeCurrent(quantity));
            }
        }
        if (!errors.isEmpty()) {
            throw new BusinessConflictException(
                    "Le stock a changé entre-temps pour " + errors.size()
                            + " article(s), rien n'a été enregistré : vérifiez les quantités comptées",
                    errors);
        }
    }
}
