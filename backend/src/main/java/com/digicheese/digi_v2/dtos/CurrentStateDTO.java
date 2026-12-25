package com.digicheese.digi_v2.dtos;

import java.util.List;

public record CurrentStateDTO(long pendingOrders, long ongoingOrders, List<String> outOfStockItems) {}
