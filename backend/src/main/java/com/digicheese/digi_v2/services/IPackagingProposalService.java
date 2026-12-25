package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.PackagingProposalDTO;
import com.digicheese.digi_v2.models.Order;

public interface IPackagingProposalService {

    PackagingProposalDTO propose(Order order);
}
