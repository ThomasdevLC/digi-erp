package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.DocumentDTO;
import com.digicheese.digi_v2.dtos.MessageDTO;
import com.digicheese.digi_v2.dtos.OrderDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.exceptions.EmailException;
import com.digicheese.digi_v2.models.CommunicationType;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.OrderStatus;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

// Never transactional as a whole: a slow or broken mail server must not hold nor cancel anything in the database
@Service
public class OrderCommunicationService implements IOrderCommunicationService {

    private static final String NO_EMAIL = "Ce client n'a pas d'adresse email";

    private final IOrderService orderService;
    private final ICustomerService customerService;
    private final IEmailService emailService;
    private final IHistoryService historyService;
    private final TransactionTemplate transactionTemplate;

    public OrderCommunicationService(
            IOrderService orderService,
            ICustomerService customerService,
            IEmailService emailService,
            IHistoryService historyService,
            TransactionTemplate transactionTemplate) {
        this.orderService = orderService;
        this.customerService = customerService;
        this.emailService = emailService;
        this.historyService = historyService;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public MessageDTO preview(Integer orderId, CommunicationType type) {
        OrderDTO order = findOrder(orderId, type);
        String recipient = customerService.getById(order.customerId()).email();
        return new MessageDTO(
                subject(order, type),
                String.join("\n", body(order, type)),
                recipient,
                recipient == null ? NO_EMAIL : emailService.getUnavailableReason());
    }

    @Override
    public MessageDTO send(Integer orderId, CommunicationType type) {
        MessageDTO message = preview(orderId, type);
        if (message.recipient() == null) {
            throw new BusinessRuleException(NO_EMAIL + ", envoyez-lui un courrier");
        }
        if (message.unavailableReason() != null) {
            throw new EmailException(message.unavailableReason());
        }
        try {
            emailService.send(message.recipient(), message.subject(), message.body());
        } catch (EmailException exception) {
            record(orderId, "Échec de l'envoi de l'email : " + type.getLabel());
            throw exception;
        }
        record(orderId, "Email envoyé : " + type.getLabel());
        return message;
    }

    @Override
    public DocumentDTO createLetter(Integer orderId, CommunicationType type) {
        OrderDTO order = findOrder(orderId, type);
        PdfReport letter = new PdfReport(subject(order, type));
        OrderTexts.recipient(order).forEach(letter::addText);
        letter.addText("");
        body(order, type).forEach(letter::addText);
        return letter.toDocument(type.getPath() + "-commande-" + orderId);
    }

    // The email address is personal data, it stays out of the history
    private void record(Integer orderId, String detail) {
        transactionTemplate.executeWithoutResult(
                status -> historyService.record(HistoryType.ORDER, orderId, HistoryAction.UPDATED, detail));
    }

    private OrderDTO findOrder(Integer orderId, CommunicationType type) {
        OrderDTO order = orderService.getById(orderId);
        if (type == CommunicationType.SHIPMENT && order.status() != OrderStatus.DONE) {
            throw new BusinessConflictException("La commande " + orderId + " est au statut « "
                    + order.status().getLabel() + " », l'avis d'expédition n'est possible qu'une fois expédiée");
        }
        return order;
    }

    private static String subject(OrderDTO order, CommunicationType type) {
        return switch (type) {
            case CONFIRMATION -> "Confirmation de votre commande n° " + order.id();
            case SHIPMENT -> "Expédition de votre commande n° " + order.id();
        };
    }

    private static List<String> body(OrderDTO order, CommunicationType type) {
        List<String> lines = new ArrayList<>(List.of("Bonjour " + OrderTexts.customerName(order) + ",", ""));
        if (type == CommunicationType.CONFIRMATION) {
            lines.add("Nous avons bien enregistré votre commande n° " + order.id() + " du "
                    + ParisTime.formatDay(order.createdAt()) + ".");
        } else {
            lines.add("Votre commande n° " + order.id() + " a été expédiée le " + ParisTime.formatDay(order.shippedAt())
                    + ".");
            if (order.trackingNumber() != null) {
                lines.add("Numéro de suivi : " + OrderTexts.clean(order.trackingNumber()));
            }
        }
        lines.addAll(List.of("", "Articles :"));
        order.lines().forEach(line -> lines.add("- " + line.quantity() + " × " + OrderTexts.clean(line.itemName())));
        lines.addAll(List.of("Total : " + order.totalPoints() + " points", "", "Adresse de livraison :"));
        lines.addAll(OrderTexts.address(order));
        lines.addAll(List.of("", "La fromagerie DIGICHEESE"));
        return lines;
    }
}
