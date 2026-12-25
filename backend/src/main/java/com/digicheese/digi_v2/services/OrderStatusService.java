package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Order;
import com.digicheese.digi_v2.models.OrderStatus;
import com.digicheese.digi_v2.repositories.OrderRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// The only place deciding how the status of an order changes
@Service
public class OrderStatusService implements IOrderStatusService {

    private final OrderRepository orderRepository;
    private final IHistoryService historyService;

    public OrderStatusService(OrderRepository orderRepository, IHistoryService historyService) {
        this.orderRepository = orderRepository;
        this.historyService = historyService;
    }

    // Part of the transaction of the action moving the order: packaging validation or shipment
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Order moveTo(Integer orderId, OrderStatus newStatus) {
        Order order = orderRepository
                .findLockedById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Aucune commande avec le numéro " + orderId));
        OrderStatus status = order.getStatus();

        if (newStatus != nextStatus(status)) {
            throw new BusinessConflictException("La commande " + orderId + " est au statut « " + status.getLabel()
                    + " », elle ne peut pas passer au statut « " + newStatus.getLabel() + " »");
        }

        order.setStatus(newStatus);
        if (newStatus == OrderStatus.DONE) {
            order.setShippedAt(Instant.now());
        } else {
            order.setProcessedAt(Instant.now());
        }
        historyService.record(
                HistoryType.ORDER,
                orderId,
                HistoryAction.UPDATED,
                "Statut : " + status.getLabel() + " → " + newStatus.getLabel());

        return order;
    }

    private static OrderStatus nextStatus(OrderStatus status) {
        return switch (status) {
            case PENDING -> OrderStatus.ONGOING;
            case ONGOING -> OrderStatus.DONE;
            case DONE -> null;
        };
    }
}
