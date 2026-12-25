package com.digicheese.digi_v2.dtos;

public record DeliveryAddressDTO(
        String streetNumber,
        String streetName,
        String addition1,
        String addition2,
        String addition3,
        String townName,
        String postalCode) {}
