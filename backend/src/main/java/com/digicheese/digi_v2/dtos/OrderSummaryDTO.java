package com.digicheese.digi_v2.dtos;

import com.digicheese.digi_v2.models.OrderStatus;
import java.time.Instant;

public record OrderSummaryDTO(
        Integer id,
        Integer customerId,
        String customerLastname,
        String customerFirstname,
        OrderStatus status,
        long totalPoints,
        long totalValueCents,
        String trackingNumber,
        Instant createdAt,
        Instant shippedAt) {}
