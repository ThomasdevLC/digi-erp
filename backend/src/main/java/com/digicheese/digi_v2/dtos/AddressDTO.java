package com.digicheese.digi_v2.dtos;

public record AddressDTO(
        Integer id,
        String streetNumber,
        String streetName,
        String addition1,
        String addition2,
        String addition3,
        Integer townId,
        String townName,
        String postalCode) {}
