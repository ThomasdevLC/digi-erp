package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.DocumentDTO;
import com.digicheese.digi_v2.dtos.MessageDTO;
import com.digicheese.digi_v2.models.CommunicationType;

public interface IOrderCommunicationService {

    MessageDTO preview(Integer orderId, CommunicationType type);

    MessageDTO send(Integer orderId, CommunicationType type);

    DocumentDTO createLetter(Integer orderId, CommunicationType type);
}
