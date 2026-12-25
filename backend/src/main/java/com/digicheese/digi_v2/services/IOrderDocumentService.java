package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.DocumentDTO;

public interface IOrderDocumentService {

    DocumentDTO createPreparationSlip(Integer orderId);
}
