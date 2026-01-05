package com.example.privatelogin.util;

import java.time.*;
import java.time.format.DateTimeFormatter;

/** Narzędzia formatujące daty. */
public final class DateFormats {
    private DateFormats() {}
    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * Uniwersalny formater: akceptuje LocalDate, LocalDateTime, java.util.Date.
     */
    public static String formatYMD(Object value){
        if (value == null) return "";
        if (value instanceof LocalDate d) return d.format(DAY);
        if (value instanceof LocalDateTime dt) return dt.toLocalDate().format(DAY);
        if (value instanceof java.util.Date ud) return DAY.format(ud.toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
        return value.toString();
    }
}
