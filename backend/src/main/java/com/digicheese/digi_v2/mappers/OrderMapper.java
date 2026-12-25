package com.digicheese.digi_v2.mappers;

import com.digicheese.digi_v2.dtos.DeliveryAddressDTO;
import com.digicheese.digi_v2.dtos.OrderDTO;
import com.digicheese.digi_v2.dtos.OrderLineDTO;
import com.digicheese.digi_v2.dtos.OrderSummaryDTO;
import com.digicheese.digi_v2.dtos.ParcelDTO;
import com.digicheese.digi_v2.models.DeliveryAddress;
import com.digicheese.digi_v2.models.Order;
import com.digicheese.digi_v2.models.OrderLine;
import com.digicheese.digi_v2.models.Parcel;
import java.util.Map;

public class OrderMapper {

    public static OrderSummaryDTO toSummaryDTO(Order order) {
        return new OrderSummaryDTO(
                order.getId(),
                order.getCustomer().getId(),
                order.getCustomer().getLastname(),
                order.getCustomer().getFirstname(),
                order.getStatus(),
                order.getTotalPoints(),
                order.getTotalValueCents(),
                order.getTrackingNumber(),
                order.getCreatedAt(),
                order.getShippedAt());
    }

    public static OrderDTO toDTO(Order order, Map<Integer, Integer> stockByItemId) {
        return new OrderDTO(
                order.getId(),
                order.getCustomer().getId(),
                order.getCustomer().getLastname(),
                order.getCustomer().getFirstname(),
                order.getStatus(),
                order.getComment(),
                toDTO(order.getDeliveryAddress()),
                order.getLines().stream()
                        .map(line -> toDTO(line, stockByItemId))
                        .toList(),
                order.getTotalPoints(),
                order.getTotalValueCents(),
                toDTO(order.getParcel()),
                order.getTrackingNumber(),
                order.getCreatedAt(),
                order.getProcessedAt(),
                order.getShippedAt(),
                order.getUpdatedBy(),
                order.getUpdatedAt());
    }

    private static DeliveryAddressDTO toDTO(DeliveryAddress address) {
        return new DeliveryAddressDTO(
                address.streetNumber(),
                address.streetName(),
                address.addition1(),
                address.addition2(),
                address.addition3(),
                address.townName(),
                address.postalCode());
    }

    private static ParcelDTO toDTO(Parcel parcel) {
        return parcel == null
                ? null
                : new ParcelDTO(
                        parcel.packagingName(),
                        parcel.packagingLengthMm(),
                        parcel.packagingWidthMm(),
                        parcel.packagingHeightMm(),
                        parcel.packagingWeightGrams(),
                        parcel.itemsVolumeMm3(),
                        parcel.fillRatePercent(),
                        parcel.totalWeightGrams(),
                        parcel.shippingFeeLabel(),
                        parcel.shippingCents());
    }

    private static OrderLineDTO toDTO(OrderLine line, Map<Integer, Integer> stockByItemId) {
        Integer itemId = line.getItem().getId();
        return new OrderLineDTO(
                itemId,
                line.getItemName(),
                line.getQuantity(),
                line.getPoints(),
                line.getValueCents(),
                line.getTotalPoints(),
                line.getTotalValueCents(),
                stockByItemId.getOrDefault(itemId, 0));
    }
}
