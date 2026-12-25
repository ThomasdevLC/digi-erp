package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.ParcelStatisticsDTO;
import com.digicheese.digi_v2.dtos.PeriodDTO;
import com.digicheese.digi_v2.services.IStatisticsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for the parcel statistics, available on /statistiques.
 * Restricted to administrators and parcel operators.
 */
@RestController
@RequestMapping("/statistiques")
@PreAuthorize("hasAnyRole('ADMIN', 'OP_COLIS')")
public class ParcelStatisticsController implements ParcelStatisticsControllerSwaggerDoc {

    private final IStatisticsService statisticsService;

    public ParcelStatisticsController(IStatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    /**
     * Returns the orders and parcels of a period, both days included.
     *
     * @param period first and last days, in the Europe/Paris time zone
     * @return the figures of the period
     */
    @Override
    @GetMapping("/colis")
    public ParcelStatisticsDTO getParcelStatistics(@Valid @ModelAttribute PeriodDTO period) {
        return statisticsService.getParcelStatistics(period);
    }
}
