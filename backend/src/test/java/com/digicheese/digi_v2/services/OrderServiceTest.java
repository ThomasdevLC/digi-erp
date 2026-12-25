package com.digicheese.digi_v2.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.digicheese.digi_v2.dtos.OrderCreateDTO;
import com.digicheese.digi_v2.dtos.OrderDTO;
import com.digicheese.digi_v2.dtos.OrderLineDTO;
import com.digicheese.digi_v2.dtos.OrderLineInputDTO;
import com.digicheese.digi_v2.dtos.OrderUpdateDTO;
import com.digicheese.digi_v2.dtos.ShipmentDTO;
import com.digicheese.digi_v2.dtos.TrackingNumberDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.models.Address;
import com.digicheese.digi_v2.models.Customer;
import com.digicheese.digi_v2.models.DeliveryAddress;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Order;
import com.digicheese.digi_v2.models.OrderLine;
import com.digicheese.digi_v2.models.OrderStatus;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.models.Town;
import com.digicheese.digi_v2.repositories.CustomerRepository;
import com.digicheese.digi_v2.repositories.OrderRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private StockRepository stockRepository;

    @Mock
    private IOrderStatusService orderStatusService;

    @Mock
    private IHistoryService historyService;

    @InjectMocks
    private OrderService orderService;

    private Item mug;
    private Item tray;
    private Address address;
    private Customer customer;

    @BeforeEach
    void createData() {
        mug = withId(new Item("Tasse", 320, 110, 90, 95, 40, 1290), 1);
        tray = withId(new Item("Plateau", 900, 400, 300, 8, 150, 3450), 2);
        customer = withId(new Customer(), 5);
        address = withId(new Address(customer), 7);
        address.setStreetNumber("1");
        address.setStreetName("rue A");
        address.setTown(new Town("Nantes", "44000"));
        customer.getAddresses().add(address);
    }

    @Test
    void createsAPendingOrderWithComputedTotalsAndCopies() {
        when(customerRepository.findById(5)).thenReturn(Optional.of(customer));
        stock(new Stock(mug, 3), new Stock(tray, 1));

        OrderDTO created = orderService.create(new OrderCreateDTO(5, 7, " ", lines(1, 3, 2, 1)));

        assertThat(created.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(created.comment()).isNull();
        assertThat(created.totalPoints()).isEqualTo(3 * 40 + 150);
        assertThat(created.totalValueCents()).isEqualTo(3 * 1290 + 3450);
        assertThat(created.deliveryAddress().postalCode()).isEqualTo("44000");
        assertThat(created.lines()).extracting(OrderLineDTO::availableQuantity).containsExactly(3, 1);
        verify(historyService).record(HistoryType.ORDER, null, HistoryAction.CREATED, "Commande créée");
    }

    @Test
    void reportsEveryShortageAndSavesNothing() {
        when(customerRepository.findById(5)).thenReturn(Optional.of(customer));
        stock(new Stock(mug, 3), new Stock(tray, 0));

        assertThatThrownBy(() -> orderService.create(new OrderCreateDTO(5, 7, null, lines(1, 4, 2, 1))))
                .isInstanceOfSatisfying(BusinessRuleException.class, exception -> {
                    assertThat(exception)
                            .hasMessage("Stock insuffisant : Tasse (demandé 4, disponible 3),"
                                    + " Plateau (demandé 1, disponible 0)");
                    assertThat(exception.getFieldErrors()).containsOnlyKeys("lines[0].quantity", "lines[1].quantity");
                });
        verify(orderRepository, never()).save(any());
        verifyNoInteractions(historyService);
    }

    @Test
    void refusesUnknownDataAndRepeatedItems() {
        assertThatThrownBy(() -> orderService.create(new OrderCreateDTO(6, 7, null, lines(1, 1))))
                .hasMessageContaining("client choisi");

        when(customerRepository.findById(5)).thenReturn(Optional.of(customer));
        assertThatThrownBy(() -> orderService.create(new OrderCreateDTO(5, 8, null, lines(1, 1))))
                .hasMessageContaining("n'appartient pas à ce client");
        assertThatThrownBy(() -> orderService.create(new OrderCreateDTO(5, 7, null, lines(9, 1))))
                .hasMessageContaining("n'existe pas");
        assertThatThrownBy(() -> orderService.create(new OrderCreateDTO(5, 7, null, lines(1, 1, 1, 2))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("qu'une fois");
    }

    @Test
    void keepsTheCopiesOfExistingLinesWhenUpdating() {
        Order order = order(OrderStatus.PENDING);
        mug.setName("Mug");
        mug.setPoints(99);
        address.setStreetName("rue B");
        stock(new Stock(mug, 5), new Stock(tray, 5));

        OrderDTO updated = orderService.update(3, new OrderUpdateDTO(null, "Fragile", lines(1, 2, 2, 1)));

        assertThat(updated.lines()).extracting(OrderLineDTO::itemName).containsExactly("Tasse", "Plateau");
        assertThat(updated.lines()).extracting(OrderLineDTO::points).containsExactly(40, 150);
        assertThat(updated.deliveryAddress().streetName()).isEqualTo("rue A");
        verify(orderRepository).saveAndFlush(order);
        verify(historyService)
                .record(HistoryType.ORDER, 3, HistoryAction.UPDATED, "Champs modifiés : commentaire, articles");
    }

    @Test
    void recordsNothingWhenNothingChanges() {
        order(OrderStatus.PENDING);
        stock(new Stock(mug, 5));

        orderService.update(3, new OrderUpdateDTO(7, null, lines(1, 1)));

        verifyNoInteractions(historyService);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
    void refusesToUpdateAnOrderNoLongerPending(OrderStatus status) {
        order(status);

        assertThatThrownBy(() -> orderService.update(3, new OrderUpdateDTO(null, "x", lines(1, 1))))
                .isInstanceOf(BusinessConflictException.class);
        verifyNoInteractions(historyService);
    }

    @Test
    void shipsWithOrWithoutATrackingNumber() {
        Order order = withId(new Order(customer), 3);
        order.setDeliveryAddress(DeliveryAddress.copyOf(address));
        when(orderStatusService.moveTo(3, OrderStatus.DONE)).thenReturn(order);

        assertThat(orderService.ship(3, new ShipmentDTO(" ")).trackingNumber()).isNull();
        verifyNoInteractions(historyService);
        assertThat(orderService.ship(3, new ShipmentDTO("AB1")).trackingNumber())
                .isEqualTo("AB1");
        verify(historyService).record(HistoryType.ORDER, 3, HistoryAction.UPDATED, "Numéro de suivi ajouté");
    }

    @Test
    void setsATrackingNumberOnlyFromThePreparation() {
        Order order = order(OrderStatus.PENDING);
        assertThatThrownBy(() -> orderService.setTrackingNumber(3, new TrackingNumberDTO("AB1")))
                .isInstanceOf(BusinessConflictException.class);

        order.setStatus(OrderStatus.ONGOING);
        order.setTrackingNumber("AB1");
        orderService.setTrackingNumber(3, new TrackingNumberDTO("AB2"));

        assertThat(order.getTrackingNumber()).isEqualTo("AB2");
        verify(historyService).record(HistoryType.ORDER, 3, HistoryAction.UPDATED, "Numéro de suivi modifié");
    }

    private Order order(OrderStatus status) {
        Order order = withId(new Order(customer), 3);
        order.setStatus(status);
        order.setDeliveryAddress(DeliveryAddress.copyOf(address));
        order.getLines().add(new OrderLine(order, mug, 1));
        when(orderRepository.findLockedById(3)).thenReturn(Optional.of(order));
        return order;
    }

    private void stock(Stock... stocks) {
        when(stockRepository.findByItemIdIn(any())).thenReturn(List.of(stocks));
    }

    private static List<OrderLineInputDTO> lines(int... itemsAndQuantities) {
        List<OrderLineInputDTO> lines = new ArrayList<>();
        for (int i = 0; i < itemsAndQuantities.length; i += 2) {
            lines.add(new OrderLineInputDTO(itemsAndQuantities[i], itemsAndQuantities[i + 1]));
        }
        return lines;
    }

    private static <T> T withId(T entity, int id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
