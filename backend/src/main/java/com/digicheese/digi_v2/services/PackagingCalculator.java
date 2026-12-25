package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Packaging;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

// A packaging is valid when each item fits in, turned if needed, and when the volumes stay under the fill rate
@Service
public class PackagingCalculator implements IPackagingCalculator {

    private static final int PERCENT = 100;

    @Override
    public Result calculate(List<ItemQuantity> items, List<Packaging> packagings, int fillRatePercent) {
        BigInteger itemsVolume = items.stream()
                .map(line ->
                        BigInteger.valueOf(line.item().getVolumeMm3()).multiply(BigInteger.valueOf(line.quantity())))
                .reduce(BigInteger.ZERO, BigInteger::add);

        List<Packaging> accepted = new ArrayList<>();
        List<Rejection> rejected = new ArrayList<>();
        for (Packaging packaging : sort(packagings)) {
            List<Item> tooLargeItems = items.stream()
                    .map(ItemQuantity::item)
                    .filter(item -> !fits(item, packaging))
                    .toList();
            if (tooLargeItems.isEmpty() && isWithinFillRate(itemsVolume, packaging, fillRatePercent)) {
                accepted.add(packaging);
            } else {
                rejected.add(new Rejection(packaging, tooLargeItems));
            }
        }
        return new Result(itemsVolume, accepted, rejected);
    }

    private static List<Packaging> sort(List<Packaging> packagings) {
        return packagings.stream()
                .sorted(Comparator.comparingLong(Packaging::getVolumeMm3)
                        .thenComparingInt(Packaging::getWeightGrams)
                        .thenComparing(Packaging::getId))
                .toList();
    }

    private static boolean fits(Item item, Packaging packaging) {
        int[] itemSizes = sorted(item.getLengthMm(), item.getWidthMm(), item.getHeightMm());
        int[] packagingSizes = sorted(packaging.getLengthMm(), packaging.getWidthMm(), packaging.getHeightMm());
        return itemSizes[0] <= packagingSizes[0]
                && itemSizes[1] <= packagingSizes[1]
                && itemSizes[2] <= packagingSizes[2];
    }

    private static int[] sorted(int... sizes) {
        Arrays.sort(sizes);
        return sizes;
    }

    // items / packaging <= rate / 100, written without any division
    private static boolean isWithinFillRate(BigInteger itemsVolume, Packaging packaging, int fillRatePercent) {
        BigInteger allowed = BigInteger.valueOf(packaging.getVolumeMm3()).multiply(BigInteger.valueOf(fillRatePercent));
        return itemsVolume.multiply(BigInteger.valueOf(PERCENT)).compareTo(allowed) <= 0;
    }
}
