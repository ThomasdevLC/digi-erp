package com.digicheese.digi_v2.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.InventoryInputDTO;
import com.digicheese.digi_v2.dtos.InventoryLineInputDTO;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.repositories.ItemRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import com.digicheese.digi_v2.services.IInventoryService;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
@WithMockUser(username = "mike@example.com", roles = "OP_STOCK")
class DocumentIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private IInventoryService inventoryService;

    @Test
    void createsTheStockReport() throws Exception {
        create("Tasse à fromage", 7312);
        create("Livre épuisé", 0);

        String text = readPdf("/documents/etat-des-stocks.pdf", "etat-des-stocks");

        assertThat(text)
                .contains("État des stocks", "2 article(s)", "Tasse à fromage", "7312", "12,05", "Livre épuisé")
                .containsPattern("édité le \\d{2}/\\d{2}/\\d{4} à \\d{2}:\\d{2}")
                .contains("Page 1");
    }

    @Test
    void neverShowsTheExpectedQuantitiesOnTheCountingSheet() throws Exception {
        create("Tasse à fromage", 7312);

        assertThat(readPdf("/documents/feuille-de-comptage.pdf", "feuille-de-comptage"))
                .contains("Feuille de comptage", "Quantité comptée", "Tasse à fromage")
                .doesNotContain("7312");
    }

    @Test
    void createsTheReportOfAnInventoryWithItsGaps() throws Exception {
        Item mug = create("Tasse à fromage", 7312);
        Item tray = create("Plateau", 5);
        int id = inventoryService
                .create(new InventoryInputDTO(
                        "Réserve côté cour",
                        List.of(
                                new InventoryLineInputDTO(mug.getId(), 7312, 7300),
                                new InventoryLineInputDTO(tray.getId(), 5, 8))))
                .id();

        assertThat(readPdf("/documents/inventaires/" + id, "inventaire-" + id))
                .contains("Rapport de l'inventaire " + id, "mike@example.com", "Commentaire : Réserve côté cour")
                .contains("2 article(s) compté(s), dont 2 avec un écart")
                .contains("7312", "7300", "-12", "+3");
    }

    @Test
    void createsTheCsvFile() throws Exception {
        create("Tasse; à fromage", 12);
        create("=1+1", 3);

        byte[] content = mockMvc.perform(get("/documents/etat-des-stocks.csv"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andExpect(header().string(
                                "Content-Disposition",
                                matchesPattern("attachment; filename=\"etat-des-stocks-\\d{4}-\\d{2}-\\d{2}\\.csv\"")))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        assertThat(new String(content, StandardCharsets.UTF_8).split("\r\n"))
                .containsExactlyInAnyOrder(
                        "\uFEFFArticle;Quantité;Points;Valeur (€);Poids (g);Longueur (mm);Largeur (mm);Hauteur (mm);"
                                + "Volume (mm³)",
                        "\"Tasse; à fromage\";12;40;12,05;300;100;90;80;720000",
                        "'=1+1;3;40;12,05;300;100;90;80;720000");
    }

    @ParameterizedTest
    @ValueSource(strings = {"etat-des-stocks.pdf", "etat-des-stocks.csv", "feuille-de-comptage.pdf"})
    void refusesToCreateAnEmptyDocument(String document) throws Exception {
        mockMvc.perform(get("/documents/" + document).accept("application/pdf", "text/csv", "*/*"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message")
                        .value("Aucun article n'est enregistré, le document ne peut pas être créé"));
    }

    @Test
    void answersNotFoundForAnUnknownInventory() throws Exception {
        mockMvc.perform(get("/documents/inventaires/-1").accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Aucun inventaire avec le numéro -1"));
    }

    private Item create(String name, int quantity) {
        Item item = itemRepository.save(new Item(name, 300, 100, 90, 80, 40, 1205));
        stockRepository.save(new Stock(item, quantity));
        return item;
    }

    private String readPdf(String url, String filename) throws Exception {
        byte[] content = mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string(
                                "Content-Disposition",
                                matchesPattern("attachment; filename=\"" + filename + "-\\d{4}-\\d{2}-\\d{2}\\.pdf\"")))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        PdfReader reader = new PdfReader(content);
        try {
            return new PdfTextExtractor(reader).getTextFromPage(1);
        } finally {
            reader.close();
        }
    }
}
