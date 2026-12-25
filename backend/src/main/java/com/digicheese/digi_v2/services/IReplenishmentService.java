package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.DocumentDTO;
import com.digicheese.digi_v2.dtos.MessageDTO;
import com.digicheese.digi_v2.dtos.RecipientDTO;

public interface IReplenishmentService {

    MessageDTO preview();

    DocumentDTO createFile();

    MessageDTO send(RecipientDTO recipient);
}
