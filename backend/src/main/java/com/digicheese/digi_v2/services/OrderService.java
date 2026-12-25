package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.OrderCreateDTO;
import com.digicheese.digi_v2.dtos.OrderDTO;
import com.digicheese.digi_v2.dtos.OrderLineInputDTO;
import com.digicheese.digi_v2.dtos.OrderSearchDTO;
import com.digicheese.digi_v2.dtos.OrderSummaryDTO;
import com.digicheese.digi_v2.dtos.OrderUpdateDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.ShipmentDTO;
import com.digicheese.digi_v2.dtos.TrackingNumberDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.mappers.OrderMapper;
import com.digicheese.digi_v2.models.Customer;
import com.digicheese.digi_v2.models.DeliveryAddress;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Order;
import com.digicheese.digi_v2.models.OrderLine;
import com.digicheese.digi_v2.models.OrderStatus;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.repositories.CustomerRepository;
import com.digicheese.digi_v2.repositories.OrderRepository;
import com.digicheese.digi_v2.repositories.OrderSpecifications;
import com.digicheese.digi_v2.repositories.StockRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OrderService implements IOrderService {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final StockRepository stockRepository;
    private final IOrderStatusService orderStatusService;
    private final IHistoryService historyService;

    public OrderService(
            OrderRepository orderRepository,
            CustomerRepository customerRepository,
            StockRepository stockRepository,
            IOrderStatusService orderStatusService,
            IHistoryService historyService) {
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.stockRepository = stockRepository;
        this.orderStatusService = orderStatusService;
        this.historyService = historyService;
    }

    @Override
    public PageDTO<OrderSummaryDTO> search(OrderSearchDTO search) {
        Sort sort = Sort.by(search.direction(), search.sort().getProperty()).and(Sort.by(Sort.Direction.DESC, "id"));
        return PageDTO.of(
                orderRepository.findAll(
                        OrderSpecifications.matching(search), PageRequest.of(search.page(), search.size(), sort)),
                OrderMapper::toSummaryDTO);
    }

    @Override
    public OrderDTO getById(Integer id) {
        return toDTO(orderRepository.findById(id).orElseThrow(() -> notFound(id)));
    }

    @Override
    public List<HistoryEntryDTO> getHistory(Integer id) {
        if (!orderRepository.existsById(id)) {
            throw notFound(id);
        }
        return historyService.getHistory(HistoryType.ORDER, id);
    }

    @Override
    @Transactional
    public OrderDTO create(OrderCreateDTO input) {
        Customer customer = customerRepository
                .findById(input.customerId())
                .orElseThrow(() -> new BusinessRuleException("Le client choisi n'existe pas"));
        Order order = new Order(customer);
        order.setDeliveryAddress(copyAddress(customer, input.addressId()));
        order.setComment(input.comment());
        applyLines(input.lines(), order);

        orderRepository.save(order);
        historyService.record(HistoryType.ORDER, order.getId(), HistoryAction.CREATED, "Commande créée");

        return toDTO(order);
    }

    @Override
    @Transactional
    public OrderDTO update(Integer id, OrderUpdateDTO input) {
        Order order = findLocked(id);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BusinessConflictException("La commande " + id + " est au statut « "
                    + order.getStatus().getLabel() + " », elle ne peut plus être modifiée");
        }

        ChangeTracker changes =
                new ChangeTracker().set("commentaire", order.getComment(), input.comment(), order::setComment);
        // Without a new address the copy stays, even if the original does not exist any more
        if (input.addressId() != null) {
            changes.set(
                    "adresse de livraison",
                    order.getDeliveryAddress(),
                    copyAddress(order.getCustomer(), input.addressId()),
                    order::setDeliveryAddress);
        }
        if (applyLines(input.lines(), order)) {
            changes.add("articles");
        }

        if (!changes.isEmpty()) {
            save(order, changes.describe());
        }
        return toDTO(order);
    }

    @Override
    @Transactional
    public OrderDTO ship(Integer id, ShipmentDTO shipment) {
        Order order = orderStatusService.moveTo(id, OrderStatus.DONE);
        applyTrackingNumber(shipment.trackingNumber(), order);
        orderRepository.saveAndFlush(order);
        return toDTO(order);
    }

    @Override
    @Transactional
    public OrderDTO setTrackingNumber(Integer id, TrackingNumberDTO input) {
        Order order = findLocked(id);
        if (order.getStatus() == OrderStatus.PENDING) {
            throw new BusinessConflictException("La commande " + id
                    + " est encore en attente, le numéro de suivi se saisit à partir de la préparation");
        }

        applyTrackingNumber(input.trackingNumber(), order);
        orderRepository.saveAndFlush(order);
        return toDTO(order);
    }

    private void applyTrackingNumber(String trackingNumber, Order order) {
        String previous = order.getTrackingNumber();
        if (trackingNumber == null || trackingNumber.equals(previous)) {
            return;
        }
        order.setTrackingNumber(trackingNumber);
        historyService.record(
                HistoryType.ORDER,
                order.getId(),
                HistoryAction.UPDATED,
                previous == null ? "Numéro de suivi ajouté" : "Numéro de suivi modifié");
    }

    // The order has to look modified even when only its lines are
    private void save(Order order, String detail) {
        order.markUpdated();
        orderRepository.saveAndFlush(order);
        historyService.record(HistoryType.ORDER, order.getId(), HistoryAction.UPDATED, detail);
    }

    // Lines already in the order keep their copy of the item. Returns whether something changed.
    private boolean applyLines(List<OrderLineInputDTO> inputs, Order order) {
        Set<Integer> itemIds = inputs.stream().map(OrderLineInputDTO::itemId).collect(Collectors.toSet());
        if (itemIds.size() != inputs.size()) {
            throw new BusinessRuleException("Un article ne peut apparaître qu'une fois dans une commande");
        }
        Map<Integer, Stock> stocks = findStocks(itemIds);
        checkStock(inputs, stocks);

        Map<Integer, OrderLine> existingLines = order.getLines().stream()
                .collect(Collectors.toMap(line -> line.getItem().getId(), Function.identity()));
        boolean changed = order.getLines()
                .removeIf(line -> !itemIds.contains(line.getItem().getId()));
        for (OrderLineInputDTO input : inputs) {
            OrderLine line = existingLines.get(input.itemId());
            if (line == null) {
                Item item = stocks.get(input.itemId()).getItem();
                order.getLines().add(new OrderLine(order, item, input.quantity()));
                changed = true;
            } else if (line.getQuantity() != input.quantity()) {
                line.setQuantity(input.quantity());
                changed = true;
            }
        }
        return changed;
    }

    // Only a check: the stock is taken when the packaging is validated
    private static void checkStock(List<OrderLineInputDTO> inputs, Map<Integer, Stock> stocks) {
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

    private static DeliveryAddress copyAddress(Customer customer, Integer addressId) {
        return customer.getAddresses().stream()
                .filter(address -> address.getId().equals(addressId))
                .findFirst()
                .map(DeliveryAddress::copyOf)
                .orElseThrow(() -> new BusinessRuleException("L'adresse choisie n'appartient pas à ce client"));
    }

    private Map<Integer, Stock> findStocks(Set<Integer> itemIds) {
        return stockRepository.findByItemIdIn(itemIds).stream()
                .collect(Collectors.toMap(stock -> stock.getItem().getId(), Function.identity()));
    }

    private OrderDTO toDTO(Order order) {
        Set<Integer> itemIds =
                order.getLines().stream().map(line -> line.getItem().getId()).collect(Collectors.toSet());
        Map<Integer, Integer> stockByItemId = findStocks(itemIds).entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey, entry -> entry.getValue().getQuantity()));
        return OrderMapper.toDTO(order, stockByItemId);
    }

    private Order findLocked(Integer id) {
        return orderRepository.findLockedById(id).orElseThrow(() -> notFound(id));
    }

    private static ResourceNotFoundException notFound(Integer id) {
        return new ResourceNotFoundException("Aucune commande avec le numéro " + id);
    }
}
