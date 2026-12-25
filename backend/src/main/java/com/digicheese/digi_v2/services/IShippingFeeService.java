package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.ShippingFeeDTO;
import com.digicheese.digi_v2.dtos.ShippingFeeInputDTO;
import java.util.Optional;

public interface IShippingFeeService extends IReferenceService<ShippingFeeInputDTO, ShippingFeeDTO> {

    ShippingFeeDTO getApplicable(int weightGrams);

    Optional<ShippingFeeDTO> findApplicable(long weightGrams);
}
