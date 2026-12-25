package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.OrderLineInputDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.StockDTO;
import com.digicheese.digi_v2.dtos.StockSearchDTO;
import java.util.List;

public interface IStockService {

    PageDTO<StockDTO> search(StockSearchDTO search);

    void takeOut(Integer orderId, List<OrderLineInputDTO> lines);
}
