package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.StockDTO;
import com.digicheese.digi_v2.dtos.StockSearchDTO;

public interface IStockService {

    PageDTO<StockDTO> search(StockSearchDTO search);
}
