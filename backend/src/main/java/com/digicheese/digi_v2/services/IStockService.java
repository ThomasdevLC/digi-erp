package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.OrderLineInputDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PaginationDTO;
import com.digicheese.digi_v2.dtos.StockCorrectionDTO;
import com.digicheese.digi_v2.dtos.StockDTO;
import com.digicheese.digi_v2.dtos.StockSearchDTO;
import java.util.List;

public interface IStockService {

    PageDTO<StockDTO> search(StockSearchDTO search);

    StockDTO getById(Integer id);

    PageDTO<HistoryEntryDTO> getMovements(Integer id, PaginationDTO pagination);

    StockDTO correct(Integer id, StockCorrectionDTO correction);

    void takeOut(Integer orderId, List<OrderLineInputDTO> lines);
}
