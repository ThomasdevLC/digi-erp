package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.OrderCreateDTO;
import com.digicheese.digi_v2.dtos.OrderDTO;
import com.digicheese.digi_v2.dtos.OrderSearchDTO;
import com.digicheese.digi_v2.dtos.OrderSummaryDTO;
import com.digicheese.digi_v2.dtos.OrderUpdateDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.ShipmentDTO;
import com.digicheese.digi_v2.dtos.TrackingNumberDTO;
import java.util.List;

public interface IOrderService {

    PageDTO<OrderSummaryDTO> search(OrderSearchDTO search);

    OrderDTO getById(Integer id);

    List<HistoryEntryDTO> getHistory(Integer id);

    OrderDTO create(OrderCreateDTO input);

    OrderDTO update(Integer id, OrderUpdateDTO input);

    OrderDTO ship(Integer id, ShipmentDTO shipment);

    OrderDTO setTrackingNumber(Integer id, TrackingNumberDTO input);
}
