package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.ActivityDTO;
import com.digicheese.digi_v2.dtos.CurrentStateDTO;
import com.digicheese.digi_v2.dtos.MonthlyActivityDTO;
import com.digicheese.digi_v2.dtos.ParcelStatisticsDTO;
import com.digicheese.digi_v2.dtos.PeriodDTO;
import com.digicheese.digi_v2.models.OrderStatus;
import com.digicheese.digi_v2.repositories.StatisticsRepository;
import com.digicheese.digi_v2.repositories.StatisticsRepository.ItemTotals;
import com.digicheese.digi_v2.repositories.StatisticsRepository.MonthlyOrders;
import com.digicheese.digi_v2.repositories.StatisticsRepository.ShipmentTotals;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class StatisticsService implements IStatisticsService {

    private static final int TOP_ITEMS = 10;

    private final StatisticsRepository statisticsRepository;

    public StatisticsService(StatisticsRepository statisticsRepository) {
        this.statisticsRepository = statisticsRepository;
    }

    @Override
    public ActivityDTO getActivity(PeriodDTO period) {
        Instant start = period.startsAt();
        Instant end = period.endsBefore();
        ShipmentTotals shipments = statisticsRepository.findShipmentTotals(start, end);
        ItemTotals items = statisticsRepository.findShippedItemTotals(start, end);
        return new ActivityDTO(
                statisticsRepository.countCreated(start, end),
                shipments.getOrders(),
                shipments.getAverageDelaySeconds(),
                items.getPoints(),
                items.getValueCents(),
                shipments.getShippingCents(),
                statisticsRepository.findTopItems(start, end, PageRequest.of(0, TOP_ITEMS)));
    }

    @Override
    public ParcelStatisticsDTO getParcelStatistics(PeriodDTO period) {
        Instant start = period.startsAt();
        Instant end = period.endsBefore();
        Map<String, Long> created = byMonth(statisticsRepository.countCreatedByMonth(start, end));
        Map<String, Long> shipped = byMonth(statisticsRepository.countShippedByMonth(start, end));
        YearMonth lastMonth = YearMonth.from(period.end());
        List<MonthlyActivityDTO> months = Stream.iterate(
                        YearMonth.from(period.start()),
                        month -> !month.isAfter(lastMonth),
                        month -> month.plusMonths(1))
                .map(YearMonth::toString)
                .map(month ->
                        new MonthlyActivityDTO(month, created.getOrDefault(month, 0L), shipped.getOrDefault(month, 0L)))
                .toList();
        ShipmentTotals shipments = statisticsRepository.findShipmentTotals(start, end);
        return new ParcelStatisticsDTO(
                months,
                statisticsRepository.countShippedByPackaging(start, end),
                shipments.getTotalWeightGrams(),
                shipments.getShippingCents());
    }

    private static Map<String, Long> byMonth(List<MonthlyOrders> months) {
        return months.stream().collect(Collectors.toMap(MonthlyOrders::getMonth, MonthlyOrders::getOrders));
    }

    @Override
    public CurrentStateDTO getCurrentState() {
        return new CurrentStateDTO(
                statisticsRepository.countByStatus(OrderStatus.PENDING),
                statisticsRepository.countByStatus(OrderStatus.ONGOING),
                statisticsRepository.findOutOfStockItems());
    }
}
