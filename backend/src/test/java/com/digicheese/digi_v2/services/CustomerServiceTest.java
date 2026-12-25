package com.digicheese.digi_v2.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.digicheese.digi_v2.dtos.AddressDTO;
import com.digicheese.digi_v2.dtos.AddressInputDTO;
import com.digicheese.digi_v2.dtos.CustomerDTO;
import com.digicheese.digi_v2.dtos.CustomerInputDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.models.Address;
import com.digicheese.digi_v2.models.Customer;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Town;
import com.digicheese.digi_v2.repositories.CustomerRepository;
import com.digicheese.digi_v2.repositories.OrderRepository;
import com.digicheese.digi_v2.repositories.TownRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private TownRepository townRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private IHistoryService historyService;

    @InjectMocks
    private CustomerService customerService;

    private final Town nantes = withId(new Town("Nantes", "44000"), 7);

    @Test
    void createsACustomerWithoutPersonalDataInItsHistory() {
        when(townRepository.findAllById(Set.of(7))).thenReturn(List.of(nantes));

        CustomerDTO created = customerService.create(input("Durand", " ", address(null, "rue A", 7)));

        assertThat(created.email()).isNull();
        assertThat(created.addresses())
                .singleElement()
                .satisfies(address -> assertThat(address.postalCode()).isEqualTo("44000"));
        verify(historyService).record(HistoryType.CUSTOMER, null, HistoryAction.CREATED, "Fiche client créée");
    }

    @Test
    void updatesAddsAndRemovesAddresses() {
        Customer customer = customerWithAddresses(10, 11);
        when(customerRepository.findById(1)).thenReturn(Optional.of(customer));
        when(townRepository.findAllById(Set.of(7))).thenReturn(List.of(nantes));

        CustomerDTO updated =
                customerService.update(1, input("Dupont", null, address(10, "rue B", 7), address(null, "rue C", 7)));

        assertThat(updated.addresses()).extracting(AddressDTO::id).containsExactly(10, null);
        assertThat(updated.addresses()).extracting(AddressDTO::streetName).containsExactly("rue B", "rue C");
        verify(historyService)
                .record(
                        HistoryType.CUSTOMER,
                        1,
                        HistoryAction.UPDATED,
                        "Champs modifiés : nom, adresse supprimée, adresse, adresse ajoutée");
    }

    @Test
    void recordsNothingWhenNothingChanges() {
        when(customerRepository.findById(1)).thenReturn(Optional.of(customerWithAddresses(10)));
        when(townRepository.findAllById(Set.of(7))).thenReturn(List.of(nantes));

        customerService.update(1, input("Durand", null, address(10, "rue A", 7)));

        verifyNoInteractions(historyService);
    }

    @Test
    void refusesTheAddressOfAnotherCustomerAndAnUnknownTown() {
        when(customerRepository.findById(1)).thenReturn(Optional.of(customerWithAddresses(10)));

        assertThatThrownBy(() -> customerService.update(1, input("Durand", null, address(99, "rue A", 7))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("n'appartient pas à ce client");
        assertThatThrownBy(() -> customerService.create(input("Durand", null, address(null, "rue A", 8))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("commune");
    }

    @Test
    void refusesAnUnknownCustomer() {
        assertThatThrownBy(() -> customerService.getHistory(5)).isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(historyService);
    }

    @Test
    void refusesToDeleteACustomerWithOrders() {
        when(customerRepository.findById(1)).thenReturn(Optional.of(customerWithAddresses(10)));
        when(orderRepository.existsByCustomerId(1)).thenReturn(true);

        assertThatThrownBy(() -> customerService.delete(1)).isInstanceOf(BusinessConflictException.class);
        verifyNoInteractions(historyService);
    }

    private static CustomerInputDTO input(String lastname, String email, AddressInputDTO... addresses) {
        return new CustomerInputDTO(null, lastname, "Alix", email, null, List.of(addresses));
    }

    private static AddressInputDTO address(Integer id, String streetName, int townId) {
        return new AddressInputDTO(id, "1", streetName, null, "", null, townId);
    }

    private Customer customerWithAddresses(int... ids) {
        Customer customer = withId(new Customer(), 1);
        customer.setLastname("Durand");
        customer.setFirstname("Alix");
        for (int id : ids) {
            Address address = withId(new Address(customer), id);
            address.setStreetNumber("1");
            address.setStreetName("rue A");
            address.setTown(nantes);
            customer.getAddresses().add(address);
        }
        return customer;
    }

    private static <T> T withId(T entity, int id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
