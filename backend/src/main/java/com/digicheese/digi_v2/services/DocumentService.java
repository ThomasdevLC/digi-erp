package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.DocumentDTO;
import com.digicheese.digi_v2.dtos.InventoryDTO;
import com.digicheese.digi_v2.dtos.InventoryLineDTO;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.repositories.StockRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DocumentService implements IDocumentService {

    private static final String CSV_TYPE = "text/csv;charset=UTF-8";

    private final StockRepository stockRepository;
    private final IInventoryService inventoryService;

    public DocumentService(StockRepository stockRepository, IInventoryService inventoryService) {
        this.stockRepository = stockRepository;
        this.inventoryService = inventoryService;
    }

    @Override
    public DocumentDTO createStockReport() {
        List<Stock> stocks = findStocks();
        PdfReport report = new PdfReport("État des stocks")
                .addText(stocks.size() + " article(s)")
                .addColumn("Article", 5)
                .addNumberColumn("Quantité", 2)
                .addNumberColumn("Points", 2)
                .addNumberColumn("Valeur (€)", 2)
                .addNumberColumn("Poids (g)", 2);
        for (Stock stock : stocks) {
            Item item = stock.getItem();
            report.addRow(
                    item.getName(),
                    String.valueOf(stock.getQuantity()),
                    String.valueOf(item.getPoints()),
                    formatEuros(item.getValueCents()),
                    String.valueOf(item.getWeightGrams()));
        }
        return report.toDocument("etat-des-stocks");
    }

    @Override
    public DocumentDTO createStockCsv() {
        CsvReport report = new CsvReport()
                .addRow(
                        "Article",
                        "Quantité",
                        "Points",
                        "Valeur (€)",
                        "Poids (g)",
                        "Longueur (mm)",
                        "Largeur (mm)",
                        "Hauteur (mm)",
                        "Volume (mm³)");
        for (Stock stock : findStocks()) {
            Item item = stock.getItem();
            report.addRow(
                    item.getName(),
                    String.valueOf(stock.getQuantity()),
                    String.valueOf(item.getPoints()),
                    formatEuros(item.getValueCents()),
                    String.valueOf(item.getWeightGrams()),
                    String.valueOf(item.getLengthMm()),
                    String.valueOf(item.getWidthMm()),
                    String.valueOf(item.getHeightMm()),
                    String.valueOf(item.getVolumeMm3()));
        }
        return new DocumentDTO("etat-des-stocks-" + ParisTime.today() + ".csv", CSV_TYPE, report.toBytes());
    }

    // Never shows the expected quantities, which would influence the counting
    @Override
    public DocumentDTO createCountingSheet() {
        PdfReport report = new PdfReport("Feuille de comptage")
                .addText("Compté par : ........................................    Le : ....................")
                .addColumn("Article", 5)
                .addColumn("Quantité comptée", 2)
                .addColumn("Observations", 3);
        findStocks().forEach(stock -> report.addRow(stock.getItem().getName(), "", ""));
        return report.toDocument("feuille-de-comptage");
    }

    @Override
    public DocumentDTO createInventoryReport(Integer inventoryId) {
        InventoryDTO inventory = inventoryService.getById(inventoryId);
        long gaps = inventory.lines().stream().filter(line -> line.gap() != 0).count();
        PdfReport report = new PdfReport("Rapport de l'inventaire " + inventoryId)
                .addText("Réalisé le " + ParisTime.formatDayAndTime(inventory.createdAt()) + " par "
                        + inventory.author());
        if (inventory.comment() != null) {
            report.addText("Commentaire : " + inventory.comment());
        }
        report.addText(inventory.lines().size() + " article(s) compté(s), dont " + gaps + " avec un écart")
                .addColumn("Article", 5)
                .addNumberColumn("Quantité théorique", 2)
                .addNumberColumn("Quantité comptée", 2)
                .addNumberColumn("Écart", 1);
        for (InventoryLineDTO line : inventory.lines()) {
            report.addRow(
                    line.itemName(),
                    String.valueOf(line.expectedQuantity()),
                    String.valueOf(line.countedQuantity()),
                    line.gap() > 0 ? "+" + line.gap() : String.valueOf(line.gap()));
        }
        return report.toDocument("inventaire-" + inventoryId);
    }

    private List<Stock> findStocks() {
        List<Stock> stocks = stockRepository.findAllByOrderByItemNameAscIdAsc();
        if (stocks.isEmpty()) {
            throw new BusinessRuleException("Aucun article n'est enregistré, le document ne peut pas être créé");
        }
        return stocks;
    }

    private static String formatEuros(int cents) {
        return cents / 100 + "," + String.format("%02d", cents % 100);
    }
}
