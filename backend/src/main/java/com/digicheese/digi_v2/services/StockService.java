package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.OrderLineInputDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PaginationDTO;
import com.digicheese.digi_v2.dtos.StockCorrectionDTO;
import com.digicheese.digi_v2.dtos.StockDTO;
import com.digicheese.digi_v2.dtos.StockSearchDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.mappers.StockMapper;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.models.StockCorrectionReason;
import com.digicheese.digi_v2.repositories.StockRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class StockService implements IStockService {

    private final StockRepository stockRepository;
    private final IHistoryService historyService;

    public StockService(StockRepository stockRepository, IHistoryService historyService) {
        this.historyService = historyService;
        this.stockRepository = stockRepository;
    }

    @Override
    public PageDTO<StockDTO> search(StockSearchDTO search) {
        // The id makes the order stable between pages when several stocks have the same value
        Sort sort = Sort.by(search.direction(), search.sort().getProperty()).and(Sort.by("id"));
        return PageDTO.of(
                stockRepository.findByItemNameContainingIgnoreCase(
                        search.name(), PageRequest.of(search.page(), search.size(), sort)),
                StockMapper::toDTO);
    }

    @Override
    public StockDTO getById(Integer id) {
        return StockMapper.toDTO(stockRepository.findById(id).orElseThrow(() -> notFound(id)));
    }

    @Override
    public PageDTO<HistoryEntryDTO> getMovements(Integer id, PaginationDTO pagination) {
        if (!stockRepository.existsById(id)) {
            throw notFound(id);
        }
        return historyService.getHistory(HistoryType.STOCK, id, pagination);
    }

    @Override
    @Transactional
    public StockDTO correct(Integer id, StockCorrectionDTO correction) {
        Stock stock = stockRepository.findLockedById(id).orElseThrow(() -> notFound(id));
        int previousQuantity = stock.getQuantity();
        if (previousQuantity != correction.expectedQuantity()) {
            throw new BusinessConflictException(
                    "Le stock de l'article " + stock.getItem().getName() + " a changé entre-temps, quantité actuelle : "
                            + previousQuantity,
                    Map.of("expectedQuantity", describeCurrent(previousQuantity)));
        }
        checkDirection(correction, previousQuantity);

        stock.adjustTo(correction.quantity());
        stockRepository.saveAndFlush(stock);
        String detail = correction.reason().getLabel() + " : " + previousQuantity + " → " + correction.quantity();
        historyService.record(
                HistoryType.STOCK,
                id,
                HistoryAction.UPDATED,
                correction.comment() == null ? detail : detail + ". " + correction.comment());
        return StockMapper.toDTO(stock);
    }

    // A reception only adds items, a loss only removes some
    private static void checkDirection(StockCorrectionDTO correction, int previousQuantity) {
        int change = correction.quantity() - previousQuantity;
        String error = null;
        if (change == 0) {
            error = "La nouvelle quantité est identique à la quantité actuelle";
        } else if (correction.reason() == StockCorrectionReason.RECEPTION && change < 0) {
            error = "Une réception ne peut pas diminuer le stock";
        } else if (correction.reason() == StockCorrectionReason.LOSS && change > 0) {
            error = "Une casse ou une perte ne peut pas augmenter le stock";
        }
        if (error != null) {
            throw new BusinessRuleException(error, Map.of("quantity", error));
        }
    }

    static String describeCurrent(int quantity) {
        return "Quantité actuelle : " + quantity;
    }

    private static ResourceNotFoundException notFound(Integer id) {
        return new ResourceNotFoundException("Aucun stock avec l'identifiant " + id);
    }

    // Part of the transaction validating a packaging
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void takeOut(Integer orderId, List<OrderLineInputDTO> lines) {
        List<Integer> itemIds = lines.stream().map(OrderLineInputDTO::itemId).toList();
        Map<Integer, Stock> stocks = byItemId(stockRepository.findLockedByItemIdIn(itemIds));
        checkQuantities(lines, stocks);

        for (OrderLineInputDTO line : lines) {
            Stock stock = stocks.get(line.itemId());
            int previousQuantity = stock.getQuantity();
            stock.takeOut(line.quantity());
            historyService.record(
                    HistoryType.STOCK,
                    stock.getId(),
                    HistoryAction.UPDATED,
                    "Sortie de " + line.quantity() + " pour la commande " + orderId + " : " + previousQuantity + " → "
                            + stock.getQuantity());
        }
    }

    static Map<Integer, Stock> byItemId(List<Stock> stocks) {
        return stocks.stream().collect(Collectors.toMap(stock -> stock.getItem().getId(), Function.identity()));
    }

    // Reports every shortage at once, for the whole order
    static void checkQuantities(List<OrderLineInputDTO> inputs, Map<Integer, Stock> stocks) {
        List<String> shortages = new ArrayList<>();
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (int i = 0; i < inputs.size(); i++) {
            OrderLineInputDTO input = inputs.get(i);
            Stock stock = stocks.get(input.itemId());
            if (stock == null) {
                throw new BusinessRuleException(
                        "Un article de la commande n'existe pas", Map.of("lines[" + i + "].itemId", "Article inconnu"));
            }
            if (stock.getQuantity() < input.quantity()) {
                String shortage = "demandé " + input.quantity() + ", disponible " + stock.getQuantity();
                shortages.add(stock.getItem().getName() + " (" + shortage + ")");
                fieldErrors.put("lines[" + i + "].quantity", "Stock insuffisant : " + shortage);
            }
        }
        if (!shortages.isEmpty()) {
            throw new BusinessRuleException("Stock insuffisant : " + String.join(", ", shortages), fieldErrors);
        }
    }
}
