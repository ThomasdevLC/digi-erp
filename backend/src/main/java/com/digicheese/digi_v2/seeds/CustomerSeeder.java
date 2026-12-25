package com.digicheese.digi_v2.seeds;

import com.digicheese.digi_v2.models.Address;
import com.digicheese.digi_v2.models.Civility;
import com.digicheese.digi_v2.models.Customer;
import com.digicheese.digi_v2.models.Town;
import com.digicheese.digi_v2.repositories.CustomerRepository;
import com.digicheese.digi_v2.repositories.TownRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
@Order(2)
public class CustomerSeeder implements CommandLineRunner {

    private boolean createdCustomers;

    private final CustomerRepository customerRepository;
    private final TownRepository townRepository;

    public CustomerSeeder(CustomerRepository customerRepository, TownRepository townRepository) {
        this.customerRepository = customerRepository;
        this.townRepository = townRepository;
    }

    @Override
    public void run(String... args) {
        List<Town> towns = townRepository.findAll(Sort.by("id"));
        if (customerRepository.count() > 0 || towns.isEmpty()) {
            return;
        }
        createdCustomers = true;

        create(Civility.MRS, "Martin", "Camille", "famille.martin@example.com", "02 40 00 00 01", towns.getFirst());
        create(Civility.MR, "Martin", "Hugo", "famille.martin@example.com", null, towns.getFirst());
        create(null, "Durand", "Alix", "alix.durand@example.com", null, towns.getLast());
        create(Civility.MRS, "Petit", "Jeanne", null, "02 40 00 00 02", towns.getLast());
    }

    // True when the customers have just been created, by this very startup
    boolean hasCreatedCustomers() {
        return createdCustomers;
    }

    private void create(Civility civility, String lastname, String firstname, String email, String phone, Town town) {
        Customer customer = new Customer();
        customer.setCivility(civility);
        customer.setLastname(lastname);
        customer.setFirstname(firstname);
        customer.setEmail(email);
        customer.setPhone(phone);

        Address address = new Address(customer);
        address.setStreetNumber("12 bis");
        address.setStreetName("rue des Fromagers");
        address.setTown(town);
        customer.getAddresses().add(address);

        customerRepository.save(customer);
    }
}
