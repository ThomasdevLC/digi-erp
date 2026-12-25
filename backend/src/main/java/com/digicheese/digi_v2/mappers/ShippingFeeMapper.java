package com.digicheese.digi_v2.mappers;

import com.digicheese.digi_v2.dtos.ShippingFeeDTO;
import com.digicheese.digi_v2.models.ShippingFee;

public class ShippingFeeMapper {

    public static ShippingFeeDTO toDTO(ShippingFee shippingFee) {
        return new ShippingFeeDTO(
                shippingFee.getId(),
                shippingFee.getLabel(),
                shippingFee.getMaxWeightGrams(),
                shippingFee.getPriceCents(),
                shippingFee.getUpdatedBy(),
                shippingFee.getUpdatedAt());
    }
}
