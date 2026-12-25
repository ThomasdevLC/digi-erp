package com.digicheese.digi_v2.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.models.Customer;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Order;
import com.digicheese.digi_v2.models.OrderStatus;
import com.digicheese.digi_v2.repositories.OrderRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderStatusServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private IHistoryService historyService;

    @InjectMocks
    private OrderStatusService orderStatusService;

    @ParameterizedTest
    @CsvSource({"PENDING, ONGOING, En attente → En préparation", "ONGOING, DONE, En préparation → Expédiée"})
    void followsTheOnlyAllowedPath(OrderStatus current, OrderStatus target, String expectedDetail) {
        Order order = order(current);

        orderStatusService.moveTo(1, target);

        assertThat(order.getStatus()).isEqualTo(target);
        assertThat(order.getShippedAt() != null).isEqualTo(target == OrderStatus.DONE);
        assertThat(order.getProcessedAt() != null).isEqualTo(target == OrderStatus.ONGOING);
        verify(historyService).record(HistoryType.ORDER, 1, HistoryAction.UPDATED, "Statut : " + expectedDetail);
    }

    @ParameterizedTest
    @CsvSource({
        "PENDING, PENDING",
        "PENDING, DONE",
        "ONGOING, PENDING",
        "ONGOING, ONGOING",
        "DONE, PENDING",
        "DONE, ONGOING",
        "DONE, DONE"
    })
    void refusesEveryOtherTransition(OrderStatus current, OrderStatus target) {
        Order order = order(current);

        assertThatThrownBy(() -> orderStatusService.moveTo(1, target)).isInstanceOf(BusinessConflictException.class);

        assertThat(order.getStatus()).isEqualTo(current);
        verifyNoInteractions(historyService);
    }

    @Test
    void refusesAnUnknownOrder() {
        assertThatThrownBy(() -> orderStatusService.moveTo(1, OrderStatus.ONGOING))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private Order order(OrderStatus status) {
        Order order = new Order(new Customer());
        order.setStatus(status);
        when(orderRepository.findLockedById(1)).thenReturn(Optional.of(order));
        return order;
    }
}
