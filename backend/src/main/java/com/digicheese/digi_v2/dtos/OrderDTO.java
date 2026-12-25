package com.digicheese.digi_v2.dtos;

import com.digicheese.digi_v2.models.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

public record OrderDTO(
        Integer id,
        Integer customerId,
        String customerLastname,
        String customerFirstname,
        OrderStatus status,
        String comment,
        DeliveryAddressDTO deliveryAddress,
        List<OrderLineDTO> lines,
        long totalPoints,
        long totalValueCents,

        @Schema(description = "Conditionnement validé, absent tant que la commande est en attente")
        ParcelDTO parcel,

        String trackingNumber,
        Instant createdAt,
        Instant processedAt,
        Instant shippedAt,
        String updatedBy,
        Instant updatedAt) {}
