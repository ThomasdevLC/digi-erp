package com.digicheese.digi_v2.models;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

// Copy of a customer's address, which stays the same whatever happens to the original
@Embeddable
public record DeliveryAddress(
        @Column(nullable = false, length = 10) String streetNumber,
        @Column(nullable = false, length = 150) String streetName,
        @Column(length = 100) String addition1,
        @Column(length = 100) String addition2,
        @Column(length = 100) String addition3,
        @Column(nullable = false, length = 100) String townName,
        @Column(nullable = false, length = 5) String postalCode) {

    public static DeliveryAddress copyOf(Address address) {
        return new DeliveryAddress(
                address.getStreetNumber(),
                address.getStreetName(),
                address.getAddition1(),
                address.getAddition2(),
                address.getAddition3(),
                address.getTown().getName(),
                address.getTown().getPostalCode());
    }
}
