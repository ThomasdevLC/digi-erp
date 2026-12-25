package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.ActivityDTO;
import com.digicheese.digi_v2.dtos.CurrentStateDTO;
import com.digicheese.digi_v2.dtos.PeriodDTO;
import com.digicheese.digi_v2.services.IStatisticsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for the business indicators, available on /indicateurs.
 * Restricted to administrators.
 */
@RestController
@RequestMapping("/indicateurs")
@PreAuthorize("hasRole('ADMIN')")
public class StatisticsController implements StatisticsControllerSwaggerDoc {

    private final IStatisticsService statisticsService;

    public StatisticsController(IStatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    /**
     * Returns the activity over a period, both days included.
     *
     * @param period first and last days, in the Europe/Paris time zone
     * @return the figures of the period
     */
    @Override
    @GetMapping("/activite")
    public ActivityDTO getActivity(@Valid @ModelAttribute PeriodDTO period) {
        return statisticsService.getActivity(period);
    }

    /**
     * Returns the current state of the orders and stocks.
     *
     * @return orders to process and items out of stock
     */
    @Override
    @GetMapping("/etat-actuel")
    public CurrentStateDTO getCurrentState() {
        return statisticsService.getCurrentState();
    }
}
