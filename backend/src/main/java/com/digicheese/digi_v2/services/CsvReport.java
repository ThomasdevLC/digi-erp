package com.digicheese.digi_v2.services;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.stream.Collectors;

// CSV opened directly by a French Excel: UTF-8 announced by a byte order mark, semicolons and Windows line ends
class CsvReport {

    private static final String BYTE_ORDER_MARK = "\uFEFF";
    private static final String FORMULA_STARTS = "=+-@\t\r\n";

    private final StringBuilder content = new StringBuilder(BYTE_ORDER_MARK);

    CsvReport addRow(String... values) {
        content.append(Arrays.stream(values).map(CsvReport::escape).collect(Collectors.joining(";")))
                .append("\r\n");
        return this;
    }

    byte[] toBytes() {
        return content.toString().getBytes(StandardCharsets.UTF_8);
    }

    // The apostrophe makes a spreadsheet read a text instead of running a formula
    private static String escape(String value) {
        boolean formula = !value.isEmpty() && FORMULA_STARTS.indexOf(value.charAt(0)) >= 0;
        String text = formula ? "'" + value : value;
        return text.matches("(?s).*[;\"\r\n].*") ? '"' + text.replace("\"", "\"\"") + '"' : text;
    }
}
