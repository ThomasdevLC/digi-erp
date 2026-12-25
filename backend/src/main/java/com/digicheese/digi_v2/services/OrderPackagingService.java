package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.OrderDTO;
import com.digicheese.digi_v2.dtos.OrderLineInputDTO;
import com.digicheese.digi_v2.dtos.PackagingChoiceDTO;
import com.digicheese.digi_v2.dtos.PackagingOptionDTO;
import com.digicheese.digi_v2.dtos.PackagingProposalDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Order;
import com.digicheese.digi_v2.models.OrderStatus;
import com.digicheese.digi_v2.models.Parcel;
import com.digicheese.digi_v2.repositories.OrderRepository;
import com.digicheese.digi_v2.repositories.PackagingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OrderPackagingService implements IOrderPackagingService {

    private final OrderRepository orderRepository;
    private final PackagingRepository packagingRepository;
    private final IPackagingProposalService packagingProposalService;
    private final IStockService stockService;
    private final IOrderService orderService;
    private final IOrderStatusService orderStatusService;
    private final IHistoryService historyService;

    public OrderPackagingService(
            OrderRepository orderRepository,
            PackagingRepository packagingRepository,
            IPackagingProposalService packagingProposalService,
            IStockService stockService,
            IOrderService orderService,
            IOrderStatusService orderStatusService,
            IHistoryService historyService) {
        this.orderRepository = orderRepository;
        this.packagingRepository = packagingRepository;
        this.packagingProposalService = packagingProposalService;
        this.stockService = stockService;
        this.orderService = orderService;
        this.orderStatusService = orderStatusService;
        this.historyService = historyService;
    }

    @Override
    public PackagingProposalDTO calculate(Integer orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow(() -> notFound(orderId));
        checkPending(order);
        return packagingProposalService.propose(order);
    }

    @Override
    @Transactional
    public OrderDTO validate(Integer orderId, PackagingChoiceDTO choice) {
        // Locked before any other reading of the order, whose status could otherwise be out of date
        Order order = orderRepository.findLockedById(orderId).orElseThrow(() -> notFound(orderId));
        checkPending(order);

        PackagingProposalDTO proposal = packagingProposalService.propose(order);
        PackagingOptionDTO option = findOption(proposal, choice.packagingId());
        stockService.takeOut(
                orderId,
                order.getLines().stream()
                        .map(line -> new OrderLineInputDTO(line.getItem().getId(), line.getQuantity()))
                        .toList());
        historyService.record(
                HistoryType.ORDER,
                orderId,
                HistoryAction.UPDATED,
                "Conditionnement validé : emballage " + option.name());
        orderStatusService.moveTo(orderId, OrderStatus.ONGOING);
        // Once the status has changed: a pending order never has a packaging, even in the middle of the transaction
        order.setParcel(
                packagingRepository.getReferenceById(option.packagingId()),
                new Parcel(
                        option.name(),
                        option.lengthMm(),
                        option.widthMm(),
                        option.heightMm(),
                        option.weightGrams(),
                        proposal.itemsVolumeMm3(),
                        proposal.fillRatePercent(),
                        Math.toIntExact(option.totalWeightGrams()),
                        option.shippingFeeLabel(),
                        option.shippingCents()));
        orderRepository.saveAndFlush(order);

        return orderService.getById(orderId);
    }

    private static PackagingOptionDTO findOption(PackagingProposalDTO proposal, Integer packagingId) {
        PackagingOptionDTO option = proposal.packagings().stream()
                .filter(accepted -> accepted.packagingId().equals(packagingId))
                .findFirst()
                .orElseThrow(() -> proposal.rejectedPackagings().stream()
                        .filter(rejected -> rejected.packagingId().equals(packagingId))
                        .findFirst()
                        .map(rejected -> new BusinessRuleException(
                                "L'emballage " + rejected.name() + " ne convient pas. " + rejected.reason()))
                        .orElseGet(() -> new BusinessRuleException("L'emballage choisi n'existe pas")));
        if (option.unavailableReason() != null) {
            throw new BusinessRuleException(option.unavailableReason());
        }
        return option;
    }

    private static void checkPending(Order order) {
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BusinessConflictException("La commande " + order.getId() + " est au statut « "
                    + order.getStatus().getLabel() + " », son conditionnement ne peut plus être modifié");
        }
    }

    private static ResourceNotFoundException notFound(Integer id) {
        return new ResourceNotFoundException("Aucune commande avec le numéro " + id);
    }
}
