package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.OrderDTO;
import com.digicheese.digi_v2.dtos.PackagingChoiceDTO;
import com.digicheese.digi_v2.dtos.PackagingProposalDTO;

public interface IOrderPackagingService {

    PackagingProposalDTO calculate(Integer orderId);

    OrderDTO validate(Integer orderId, PackagingChoiceDTO choice);
}
