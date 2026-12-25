package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.DocumentDTO;
import com.digicheese.digi_v2.dtos.OrderDTO;
import com.digicheese.digi_v2.dtos.ParcelDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.models.OrderStatus;
import org.springframework.stereotype.Service;

@Service
public class OrderDocumentService implements IOrderDocumentService {

    private final IOrderService orderService;

    public OrderDocumentService(IOrderService orderService) {
        this.orderService = orderService;
    }

    @Override
    public DocumentDTO createPreparationSlip(Integer orderId) {
        OrderDTO order = orderService.getById(orderId);
        if (order.status() == OrderStatus.PENDING) {
            throw new BusinessConflictException("La commande " + orderId
                    + " est encore en attente, le bon de préparation est disponible après le conditionnement");
        }

        PdfReport slip = new PdfReport("Bon de préparation de la commande " + orderId);
        OrderTexts.recipient(order).forEach(slip::addText);
        slip.addText("").addText("Emballage : " + describe(order.parcel()));
        if (order.comment() != null) {
            slip.addText("Commentaire : " + OrderTexts.clean(order.comment()));
        }
        slip.addColumn("Article", 5).addNumberColumn("Quantité", 2).addColumn("Préparé", 2);
        order.lines()
                .forEach(line -> slip.addRow(OrderTexts.clean(line.itemName()), String.valueOf(line.quantity()), ""));
        return slip.toDocument("bon-de-preparation-commande-" + orderId);
    }

    // Absent from the orders prepared before packagings were saved
    private static String describe(ParcelDTO parcel) {
        return parcel == null
                ? "non enregistré"
                : OrderTexts.clean(parcel.packagingName()) + ", " + parcel.packagingLengthMm() + " × "
                        + parcel.packagingWidthMm() + " × " + parcel.packagingHeightMm() + " mm, poids total "
                        + parcel.totalWeightGrams() + " g";
    }
}
