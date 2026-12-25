package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.DocumentDTO;
import com.digicheese.digi_v2.dtos.MessageDTO;
import com.digicheese.digi_v2.dtos.RecipientDTO;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.models.SettingCode;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.repositories.StockRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

// Not transactional: nothing is written, and the database must not wait for the mail server
@Service
public class ReplenishmentService implements IReplenishmentService {

    private static final String SUBJECT = "Réapprovisionnement des stocks DIGICHEESE";

    private final StockRepository stockRepository;
    private final ISettingService settingService;
    private final IEmailService emailService;

    public ReplenishmentService(
            StockRepository stockRepository, ISettingService settingService, IEmailService emailService) {
        this.stockRepository = stockRepository;
        this.settingService = settingService;
        this.emailService = emailService;
    }

    @Override
    public MessageDTO preview() {
        return new MessageDTO(SUBJECT, String.join("\n", createLines()), null, emailService.getUnavailableReason());
    }

    @Override
    public DocumentDTO createFile() {
        String content = SUBJECT + "\r\n\r\n" + String.join("\r\n", createLines()) + "\r\n";
        return new DocumentDTO(
                "reapprovisionnement-" + ParisTime.today() + ".txt",
                "text/plain;charset=UTF-8",
                content.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public MessageDTO send(RecipientDTO recipient) {
        MessageDTO message = preview();
        emailService.send(recipient.recipient(), message.subject(), message.body());
        return new MessageDTO(message.subject(), message.body(), recipient.recipient(), null);
    }

    private List<String> createLines() {
        int threshold = settingService.getValue(SettingCode.STOCK_ALERT_THRESHOLD);
        List<Stock> outOfStock = stockRepository.findByQuantityOrderByItemNameAscIdAsc(0);
        List<Stock> low = stockRepository.findByQuantityBetweenOrderByItemNameAscIdAsc(1, threshold - 1);
        if (outOfStock.isEmpty() && low.isEmpty()) {
            throw new BusinessRuleException(
                    "Aucun article à réapprovisionner : aucune rupture ni stock inférieur à " + threshold);
        }

        List<String> lines = new ArrayList<>(List.of("État du " + ParisTime.formatDayAndTime(Instant.now()), ""));
        if (!outOfStock.isEmpty()) {
            lines.add("Articles en rupture :");
            outOfStock.forEach(stock -> lines.add("- " + name(stock)));
        }
        if (!low.isEmpty()) {
            if (!outOfStock.isEmpty()) {
                lines.add("");
            }
            lines.add("Articles sous le seuil d'alerte de " + threshold + " :");
            low.forEach(stock -> lines.add("- " + name(stock) + " : " + stock.getQuantity() + " en stock"));
        }
        return lines;
    }

    private static String name(Stock stock) {
        return OrderTexts.clean(stock.getItem().getName());
    }
}
