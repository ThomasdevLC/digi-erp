package com.digicheese.digi_v2.services;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

// Dates as printed on documents and messages
final class ParisTime {

    private static final ZoneId ZONE = ZoneId.of("Europe/Paris");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DAY_AND_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

    private ParisTime() {}

    static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    static String formatDay(Instant instant) {
        return DAY.format(instant.atZone(ZONE));
    }

    static String formatDayAndTime(Instant instant) {
        return DAY_AND_TIME.format(instant.atZone(ZONE));
    }
}
