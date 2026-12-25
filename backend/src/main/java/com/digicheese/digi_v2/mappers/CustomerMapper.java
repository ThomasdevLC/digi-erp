package com.digicheese.digi_v2.mappers;

import com.digicheese.digi_v2.dtos.AddressDTO;
import com.digicheese.digi_v2.dtos.CustomerDTO;
import com.digicheese.digi_v2.dtos.CustomerSummaryDTO;
import com.digicheese.digi_v2.models.Address;
import com.digicheese.digi_v2.models.Customer;

public class CustomerMapper {

    public static CustomerSummaryDTO toSummaryDTO(Customer customer) {
        return new CustomerSummaryDTO(
                customer.getId(),
                customer.getCivility(),
                customer.getLastname(),
                customer.getFirstname(),
                customer.getEmail(),
                customer.getPhone());
    }

    public static CustomerDTO toDTO(Customer customer) {
        return new CustomerDTO(
                customer.getId(),
                customer.getCivility(),
                customer.getLastname(),
                customer.getFirstname(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getAddresses().stream().map(CustomerMapper::toDTO).toList(),
                customer.getUpdatedBy(),
                customer.getUpdatedAt());
    }

    private static AddressDTO toDTO(Address address) {
        return new AddressDTO(
                address.getId(),
                address.getStreetNumber(),
                address.getStreetName(),
                address.getAddition1(),
                address.getAddition2(),
                address.getAddition3(),
                address.getTown().getId(),
                address.getTown().getName(),
                address.getTown().getPostalCode());
    }
}
