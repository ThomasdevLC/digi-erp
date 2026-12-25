package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.AddressInputDTO;
import com.digicheese.digi_v2.dtos.CustomerDTO;
import com.digicheese.digi_v2.dtos.CustomerInputDTO;
import com.digicheese.digi_v2.dtos.CustomerSearchDTO;
import com.digicheese.digi_v2.dtos.CustomerSummaryDTO;
import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.mappers.CustomerMapper;
import com.digicheese.digi_v2.models.Address;
import com.digicheese.digi_v2.models.Customer;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Town;
import com.digicheese.digi_v2.repositories.CustomerRepository;
import com.digicheese.digi_v2.repositories.OrderRepository;
import com.digicheese.digi_v2.repositories.TownRepository;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerService implements ICustomerService {

    private final CustomerRepository customerRepository;
    private final TownRepository townRepository;
    private final OrderRepository orderRepository;
    private final IHistoryService historyService;

    public CustomerService(
            CustomerRepository customerRepository,
            TownRepository townRepository,
            OrderRepository orderRepository,
            IHistoryService historyService) {
        this.customerRepository = customerRepository;
        this.townRepository = townRepository;
        this.orderRepository = orderRepository;
        this.historyService = historyService;
    }

    @Override
    public PageDTO<CustomerSummaryDTO> search(CustomerSearchDTO search) {
        Sort sort =
                Sort.by(search.direction(), search.sort().getProperty()).and(Sort.by("lastname", "firstname", "id"));
        String text = search.search();
        return PageDTO.of(
                customerRepository
                        .findByLastnameContainingIgnoreCaseOrFirstnameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                                text, text, text, PageRequest.of(search.page(), search.size(), sort)),
                CustomerMapper::toSummaryDTO);
    }

    @Override
    public CustomerDTO getById(Integer id) {
        return CustomerMapper.toDTO(findCustomer(id));
    }

    @Override
    public List<HistoryEntryDTO> getHistory(Integer id) {
        findCustomer(id);
        return historyService.getHistory(HistoryType.CUSTOMER, id);
    }

    // The history never quotes personal data: it outlives the customer
    @Override
    @Transactional
    public CustomerDTO create(CustomerInputDTO input) {
        Customer customer = new Customer();
        apply(input, customer);
        customerRepository.save(customer);
        historyService.record(HistoryType.CUSTOMER, customer.getId(), HistoryAction.CREATED, "Fiche client créée");

        return CustomerMapper.toDTO(customer);
    }

    @Override
    @Transactional
    public CustomerDTO update(Integer id, CustomerInputDTO input) {
        Customer customer = findCustomer(id);
        ChangeTracker changes = apply(input, customer);
        if (!changes.isEmpty()) {
            // The customer has to look modified even when only its addresses are
            customer.markUpdated();
            customerRepository.saveAndFlush(customer);
            historyService.record(HistoryType.CUSTOMER, id, HistoryAction.UPDATED, changes.describe());
        }

        return CustomerMapper.toDTO(customer);
    }

    @Override
    @Transactional
    public void delete(Integer id) {
        Customer customer = findCustomer(id);
        if (orderRepository.existsByCustomerId(id)) {
            throw new BusinessConflictException("Ce client ne peut pas être supprimé : il a des commandes");
        }
        historyService.record(HistoryType.CUSTOMER, id, HistoryAction.DELETED, "Fiche client supprimée");
        customerRepository.delete(customer);
    }

    private Customer findCustomer(Integer id) {
        return customerRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun client avec l'identifiant " + id));
    }

    private ChangeTracker apply(CustomerInputDTO input, Customer customer) {
        ChangeTracker changes = new ChangeTracker()
                .set("civilité", customer.getCivility(), input.civility(), customer::setCivility)
                .set("nom", customer.getLastname(), input.lastname(), customer::setLastname)
                .set("prénom", customer.getFirstname(), input.firstname(), customer::setFirstname)
                .set("email", customer.getEmail(), input.email(), customer::setEmail)
                .set("téléphone", customer.getPhone(), input.phone(), customer::setPhone);
        applyAddresses(input.addresses(), customer, changes);
        return changes;
    }

    // Known addresses keep their id, those missing from the input are removed
    private void applyAddresses(List<AddressInputDTO> inputs, Customer customer, ChangeTracker changes) {
        Map<Integer, Address> existingAddresses =
                customer.getAddresses().stream().collect(Collectors.toMap(Address::getId, Function.identity()));
        List<Integer> keptIds = inputs.stream()
                .map(AddressInputDTO::id)
                .filter(Objects::nonNull)
                .toList();
        if (keptIds.size() != Set.copyOf(keptIds).size()
                || !existingAddresses.keySet().containsAll(keptIds)) {
            throw new BusinessRuleException("Une des adresses à modifier n'appartient pas à ce client");
        }

        if (customer.getAddresses().removeIf(address -> !keptIds.contains(address.getId()))) {
            changes.add("adresse supprimée");
        }

        Map<Integer, Town> towns = findTowns(inputs);
        for (AddressInputDTO input : inputs) {
            Town town = towns.get(input.townId());
            if (input.id() == null) {
                Address address = new Address(customer);
                applyAddress(input, town, address);
                customer.getAddresses().add(address);
                changes.add("adresse ajoutée");
            } else if (!applyAddress(input, town, existingAddresses.get(input.id()))
                    .isEmpty()) {
                changes.add("adresse");
            }
        }
    }

    private ChangeTracker applyAddress(AddressInputDTO input, Town town, Address address) {
        return new ChangeTracker()
                .set("numéro", address.getStreetNumber(), input.streetNumber(), address::setStreetNumber)
                .set("voie", address.getStreetName(), input.streetName(), address::setStreetName)
                .set("complément 1", address.getAddition1(), input.addition1(), address::setAddition1)
                .set("complément 2", address.getAddition2(), input.addition2(), address::setAddition2)
                .set("complément 3", address.getAddition3(), input.addition3(), address::setAddition3)
                .set("commune", address.getTown(), town, address::setTown);
    }

    private Map<Integer, Town> findTowns(List<AddressInputDTO> inputs) {
        Set<Integer> townIds = inputs.stream().map(AddressInputDTO::townId).collect(Collectors.toSet());
        Map<Integer, Town> towns = townRepository.findAllById(townIds).stream()
                .collect(Collectors.toMap(Town::getId, Function.identity()));
        if (towns.size() != townIds.size()) {
            throw new BusinessRuleException("La commune choisie n'existe pas");
        }
        return towns;
    }
}
