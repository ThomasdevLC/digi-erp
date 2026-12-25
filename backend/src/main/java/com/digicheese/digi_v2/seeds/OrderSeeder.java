package com.digicheese.digi_v2.seeds;

import com.digicheese.digi_v2.dtos.OrderCreateDTO;
import com.digicheese.digi_v2.dtos.OrderLineInputDTO;
import com.digicheese.digi_v2.dtos.PackagingChoiceDTO;
import com.digicheese.digi_v2.dtos.ShipmentDTO;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.models.Customer;
import com.digicheese.digi_v2.repositories.CustomerRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import com.digicheese.digi_v2.services.ICustomerService;
import com.digicheese.digi_v2.services.IOrderPackagingService;
import com.digicheese.digi_v2.services.IOrderService;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
@Order(3)
public class OrderSeeder implements CommandLineRunner {

    private static final int TOO_MANY_ITEMS = 9;

    private final StockSeeder stockSeeder;
    private final CustomerSeeder customerSeeder;
    private final CustomerRepository customerRepository;
    private final StockRepository stockRepository;
    private final ICustomerService customerService;
    private final IOrderService orderService;
    private final IOrderPackagingService orderPackagingService;

    public OrderSeeder(
            StockSeeder stockSeeder,
            CustomerSeeder customerSeeder,
            CustomerRepository customerRepository,
            StockRepository stockRepository,
            ICustomerService customerService,
            IOrderService orderService,
            IOrderPackagingService orderPackagingService) {
        this.stockSeeder = stockSeeder;
        this.customerSeeder = customerSeeder;
        this.customerRepository = customerRepository;
        this.stockRepository = stockRepository;
        this.customerService = customerService;
        this.orderService = orderService;
        this.orderPackagingService = orderPackagingService;
    }

    // Goes through the services, so that demo orders follow the same rules as the real ones.
    // Only uses items and customers created by this startup: existing data are never changed.
    @Override
    public void run(String... args) {
        if (!stockSeeder.hasCreatedItems() || !customerSeeder.hasCreatedCustomers()) {
            return;
        }
        List<Customer> customers = customerRepository.findAll(Sort.by("id"));
        List<OrderLineInputDTO> lines = stockRepository.findAll(Sort.by("id")).stream()
                .filter(stock -> stock.getQuantity() > 0)
                .limit(2)
                .map(stock -> new OrderLineInputDTO(stock.getItem().getId(), 1))
                .toList();

        create(customers.getFirst(), "Emballage cadeau", lines);
        create(customers.getLast(), null, lines.subList(0, 1));
        prepare(create(customers.getFirst(), null, lines.subList(0, 1)));
        Integer shipped = create(customers.getLast(), null, lines);
        if (prepare(shipped)) {
            orderService.ship(shipped, new ShipmentDTO("DEMO-0001"));
        }
        createTooLarge(customers.getFirst());
    }

    // Enough items to exceed the volume of the largest demo packaging
    private void createTooLarge(Customer customer) {
        stockRepository
                .findByItemNameContainingIgnoreCase("Set à raclette", PageRequest.of(0, 1))
                .filter(stock -> stock.getQuantity() >= TOO_MANY_ITEMS)
                .forEach(stock -> create(
                        customer,
                        "Aucun emballage possible",
                        List.of(new OrderLineInputDTO(stock.getItem().getId(), TOO_MANY_ITEMS))));
    }

    private Integer create(Customer customer, String comment, List<OrderLineInputDTO> lines) {
        Integer addressId =
                customerService.getById(customer.getId()).addresses().getFirst().id();
        return orderService
                .create(new OrderCreateDTO(customer.getId(), addressId, comment, lines))
                .id();
    }

    // The order stays pending when the current reference data offer no packaging for it
    private boolean prepare(Integer orderId) {
        try {
            Integer packagingId = orderPackagingService.calculate(orderId).recommendedPackagingId();
            orderPackagingService.validate(orderId, new PackagingChoiceDTO(packagingId));
            return true;
        } catch (BusinessRuleException exception) {
            return false;
        }
    }
}
