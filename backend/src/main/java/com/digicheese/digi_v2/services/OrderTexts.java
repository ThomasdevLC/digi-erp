package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.DeliveryAddressDTO;
import com.digicheese.digi_v2.dtos.OrderDTO;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

// Parts shared by the messages and the documents of an order
final class OrderTexts {

    private OrderTexts() {}

    // One line whatever was typed: a value can never add lines to a message
    static String clean(String value) {
        return value.replaceAll("[\\p{Cntrl}\\p{Z}]+", " ").trim();
    }

    static String customerName(OrderDTO order) {
        return clean(order.customerFirstname() + " " + order.customerLastname());
    }

    static List<String> recipient(OrderDTO order) {
        return Stream.concat(Stream.of(customerName(order)), address(order).stream())
                .toList();
    }

    static List<String> address(OrderDTO order) {
        DeliveryAddressDTO address = order.deliveryAddress();
        return Stream.of(
                        address.streetNumber() + " " + address.streetName(),
                        address.addition1(),
                        address.addition2(),
                        address.addition3(),
                        address.postalCode() + " " + address.townName())
                .filter(Objects::nonNull)
                .map(OrderTexts::clean)
                .toList();
    }
}
