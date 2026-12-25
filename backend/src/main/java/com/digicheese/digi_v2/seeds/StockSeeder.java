package com.digicheese.digi_v2.seeds;

import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.repositories.ItemRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
@Order(1)
public class StockSeeder implements CommandLineRunner {

    private boolean createdItems;

    private final ItemRepository itemRepository;
    private final StockRepository stockRepository;

    public StockSeeder(ItemRepository itemRepository, StockRepository stockRepository) {
        this.itemRepository = itemRepository;
        this.stockRepository = stockRepository;
    }

    @Override
    public void run(String... args) {
        if (itemRepository.count() > 0) {
            return;
        }
        createdItems = true;

        create(new Item("Tasse à fromage", 320, 110, 90, 95, 40, 1290), 120);
        create(new Item("Planche à découper", 850, 350, 220, 20, 120, 2490), 35);
        create(new Item("Couteau à fromage", 140, 240, 35, 25, 60, 890), 80);
        create(new Item("Plateau en ardoise", 1200, 400, 300, 8, 150, 3450), 18);
        create(new Item("Cloche en verre", 980, 220, 220, 180, 200, 4200), 6);
        create(new Item("Tablier Digicheese", 210, 300, 250, 30, 80, 1890), 54);
        create(new Item("Porte-clés vache", 25, 60, 40, 10, 10, 350), 400);
        create(new Item("Magnet comté", 15, 70, 50, 5, 8, 290), 250);
        create(new Item("Sac isotherme", 260, 380, 300, 40, 70, 1590), 42);
        create(new Item("Livre de recettes", 640, 260, 200, 22, 110, 2200), 0);
        create(new Item("Set à raclette", 1500, 320, 240, 120, 250, 3900), 9);
        create(new Item("Torchon à carreaux", 90, 250, 180, 15, 30, 650), 150);
    }

    // True when the items have just been created, by this very startup
    boolean hasCreatedItems() {
        return createdItems;
    }

    private void create(Item item, int quantity) {
        stockRepository.save(new Stock(itemRepository.save(item), quantity));
    }
}
