package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.ActivityDTO;
import com.digicheese.digi_v2.dtos.CurrentStateDTO;
import com.digicheese.digi_v2.dtos.PeriodDTO;

public interface IStatisticsService {

    ActivityDTO getActivity(PeriodDTO period);

    CurrentStateDTO getCurrentState();
}
