package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.InventoryDTO;
import com.digicheese.digi_v2.dtos.InventoryInputDTO;
import com.digicheese.digi_v2.dtos.InventorySummaryDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PaginationDTO;

public interface IInventoryService {

    PageDTO<InventorySummaryDTO> getAll(PaginationDTO pagination);

    InventoryDTO getById(Integer id);

    InventoryDTO create(InventoryInputDTO input);
}
