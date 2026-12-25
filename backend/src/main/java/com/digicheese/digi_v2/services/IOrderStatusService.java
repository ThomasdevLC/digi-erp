package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.models.Order;
import com.digicheese.digi_v2.models.OrderStatus;

public interface IOrderStatusService {

    Order moveTo(Integer orderId, OrderStatus newStatus);
}
