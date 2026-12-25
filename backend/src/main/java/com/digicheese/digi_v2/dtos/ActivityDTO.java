package com.digicheese.digi_v2.dtos;

import java.util.List;

public record ActivityDTO(
        long createdOrders,
        long shippedOrders,
        // Null when no order was shipped
        Long averageDelaySeconds,
        long shippedPoints,
        long shippedValueCents,
        long shippingCents,
        List<TopItemDTO> topItems) {}
