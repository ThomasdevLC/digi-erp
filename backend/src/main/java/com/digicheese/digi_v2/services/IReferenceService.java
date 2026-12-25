package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PageSearchDTO;

public interface IReferenceService<I, D> {

    PageDTO<D> search(PageSearchDTO search);

    D getById(Integer id);

    D create(I input);

    D update(Integer id, I input);

    void delete(Integer id);
}
