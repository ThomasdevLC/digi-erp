package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.ItemDTO;
import com.digicheese.digi_v2.dtos.ItemInputDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.DuplicateResourceException;
import com.digicheese.digi_v2.mappers.ItemMapper;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.repositories.ItemRepository;
import com.digicheese.digi_v2.repositories.OrderRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class ItemService extends AbstractReferenceService<Item, ItemInputDTO, ItemDTO> implements IItemService {

    private final ItemRepository itemRepository;
    private final StockRepository stockRepository;
    private final OrderRepository orderRepository;

    public ItemService(
            ItemRepository itemRepository,
            StockRepository stockRepository,
            OrderRepository orderRepository,
            IHistoryService historyService) {
        super(itemRepository, historyService, HistoryType.ITEM);
        this.itemRepository = itemRepository;
        this.stockRepository = stockRepository;
        this.orderRepository = orderRepository;
    }

    @Override
    protected Page<Item> find(String search, Pageable pageable) {
        return itemRepository.findByNameContainingIgnoreCase(search, pageable);
    }

    @Override
    protected Sort defaultSort() {
        return Sort.by("name");
    }

    @Override
    protected Item newEntity() {
        return new Item();
    }

    @Override
    protected void checkUnique(ItemInputDTO input, Integer id) {
        itemRepository.findByNameIgnoreCase(input.name()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("L'article " + input.name() + " existe déjà");
            }
        });
    }

    @Override
    protected void apply(ItemInputDTO input, Item item, ChangeTracker changes) {
        changes.set("nom", item.getName(), input.name(), item::setName)
                .set("poids", item.getWeightGrams(), input.weightGrams(), item::setWeightGrams)
                .set("longueur", item.getLengthMm(), input.lengthMm(), item::setLengthMm)
                .set("largeur", item.getWidthMm(), input.widthMm(), item::setWidthMm)
                .set("hauteur", item.getHeightMm(), input.heightMm(), item::setHeightMm)
                .set("points", item.getPoints(), input.points(), item::setPoints)
                .set("valeur", item.getValueCents(), input.valueCents(), item::setValueCents);
    }

    @Override
    protected ItemDTO toDTO(Item item) {
        return ItemMapper.toDTO(item);
    }

    @Override
    protected String describe(Item item) {
        return "Article " + item.getName();
    }

    @Override
    protected String notFoundMessage(Integer id) {
        return "Aucun article avec l'identifiant " + id;
    }

    @Override
    protected void afterCreation(Item item) {
        stockRepository.save(new Stock(item, 0));
    }

    @Override
    protected void beforeDeletion(Item item) {
        if (orderRepository.existsByLinesItemId(item.getId())) {
            throw new BusinessConflictException(
                    "L'article " + item.getName() + " ne peut pas être supprimé : des commandes l'utilisent");
        }
        stockRepository.findLockedByItemId(item.getId()).ifPresent(stock -> {
            if (stock.getQuantity() > 0) {
                throw new BusinessConflictException("L'article " + item.getName()
                        + " ne peut pas être supprimé : il en reste " + stock.getQuantity() + " en stock");
            }
            stockRepository.delete(stock);
        });
    }
}
