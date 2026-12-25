package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Packaging;
import java.math.BigInteger;
import java.util.List;

// The packaging rule stands alone behind this interface: another one can replace it without changing the rest
public interface IPackagingCalculator {

    Result calculate(List<ItemQuantity> items, List<Packaging> packagings, int fillRatePercent);

    record ItemQuantity(Item item, int quantity) {}

    // Accepted packagings go from the best to the worst
    record Result(BigInteger itemsVolumeMm3, List<Packaging> accepted, List<Rejection> rejected) {}

    // Without too large items, the volume is the reason
    record Rejection(Packaging packaging, List<Item> tooLargeItems) {}
}
