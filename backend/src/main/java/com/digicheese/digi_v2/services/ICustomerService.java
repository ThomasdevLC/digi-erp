package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.CustomerDTO;
import com.digicheese.digi_v2.dtos.CustomerInputDTO;
import com.digicheese.digi_v2.dtos.CustomerSearchDTO;
import com.digicheese.digi_v2.dtos.CustomerSummaryDTO;
import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import java.util.List;

public interface ICustomerService {

    PageDTO<CustomerSummaryDTO> search(CustomerSearchDTO search);

    CustomerDTO getById(Integer id);

    List<HistoryEntryDTO> getHistory(Integer id);

    CustomerDTO create(CustomerInputDTO input);

    CustomerDTO update(Integer id, CustomerInputDTO input);

    void delete(Integer id);
}
