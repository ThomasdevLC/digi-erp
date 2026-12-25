package com.digicheese.digi_v2.dtos;

import java.util.List;

public record ParcelStatisticsDTO(
        List<MonthlyActivityDTO> months,
        List<PackagingUsageDTO> packagings,
        long totalWeightGrams,
        long shippingCents) {}
