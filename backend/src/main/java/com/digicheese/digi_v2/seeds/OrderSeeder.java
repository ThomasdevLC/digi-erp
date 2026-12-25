package com.digicheese.digi_v2.seeds;

import com.digicheese.digi_v2.dtos.OrderCreateDTO;
import com.digicheese.digi_v2.dtos.OrderLineInputDTO;
import com.digicheese.digi_v2.dtos.ShipmentDTO;
import com.digicheese.digi_v2.models.Customer;
import com.digicheese.digi_v2.models.OrderStatus;
import com.digicheese.digi_v2.repositories.CustomerRepository;
import com.digicheese.digi_v2.repositories.OrderRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import com.digicheese.digi_v2.services.ICustomerService;
import com.digicheese.digi_v2.services.IOrderService;
import com.digicheese.digi_v2.services.IOrderStatusService;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@Profile("dev")
@Order(3)
public class OrderSeeder implements CommandLineRunner {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final StockRepository stockRepository;
    private final ICustomerService customerService;
    private final IOrderService orderService;
    private final IOrderStatusService orderStatusService;
    private final TransactionTemplate transactionTemplate;

    public OrderSeeder(
            OrderRepository orderRepository,
            CustomerRepository customerRepository,
            StockRepository stockRepository,
            ICustomerService customerService,
            IOrderService orderService,
            IOrderStatusService orderStatusService,
            TransactionTemplate transactionTemplate) {
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.stockRepository = stockRepository;
        this.customerService = customerService;
        this.orderService = orderService;
        this.orderStatusService = orderStatusService;
        this.transactionTemplate = transactionTemplate;
    }

    // Goes through the services, so that demo orders follow the same rules as the real ones
    @Override
    public void run(String... args) {
        List<Customer> customers = customerRepository.findAll(Sort.by("id"));
        List<OrderLineInputDTO> lines = stockRepository.findAll(Sort.by("id")).stream()
                .filter(stock -> stock.getQuantity() > 0)
                .limit(2)
                .map(stock -> new OrderLineInputDTO(stock.getItem().getId(), 1))
                .toList();
        if (orderRepository.count() > 0 || customers.isEmpty() || lines.isEmpty()) {
            return;
        }

        create(customers.getFirst(), "Emballage cadeau", lines);
        create(customers.getLast(), null, lines.subList(0, 1));
        startPreparation(create(customers.getFirst(), null, lines.subList(0, 1)));
        Integer shipped = create(customers.getLast(), null, lines);
        startPreparation(shipped);
        orderService.ship(shipped, new ShipmentDTO("DEMO-0001"));
    }

    private Integer create(Customer customer, String comment, List<OrderLineInputDTO> lines) {
        Integer addressId =
                customerService.getById(customer.getId()).addresses().getFirst().id();
        return orderService
                .create(new OrderCreateDTO(customer.getId(), addressId, comment, lines))
                .id();
    }

    private void startPreparation(Integer orderId) {
        transactionTemplate.executeWithoutResult(status -> orderStatusService.moveTo(orderId, OrderStatus.ONGOING));
    }
}
