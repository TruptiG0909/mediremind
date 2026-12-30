package com.androidstudio.mediremind.utils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class DateUtils {

    public static final String DATE_FORMAT    = "yyyy-MM-dd";
    public static final String DISPLAY_FORMAT = "dd MMM yyyy"; // shows year always

    /**
     * Locale used for every value that is STORED or COMPARED (DB dates, "HH:mm" times).
     * Using Locale.getDefault() here produced non-ASCII digits on some locales
     * (e.g. Arabic, Persian, Bengali), breaking string comparisons and range queries.
     */
    public static final Locale STORAGE_LOCALE = Locale.US;

    public static String today() {
        return new SimpleDateFormat(DATE_FORMAT, STORAGE_LOCALE).format(new Date());
    }

    /** Formats a Calendar as yyyy-MM-dd (storage format). */
    public static String formatStorageDate(Calendar cal) {
        return new SimpleDateFormat(DATE_FORMAT, STORAGE_LOCALE).format(cal.getTime());
    }

    /** Formats hour/minute as HH:mm (storage format). */
    public static String formatStorageTime(int hour, int minute) {
        return String.format(STORAGE_LOCALE, "%02d:%02d", hour, minute);
    }

    /** Parses yyyy-MM-dd into a Calendar at local midnight, or null if invalid. */
    public static Calendar parseDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return null;
        try {
            SimpleDateFormat f = new SimpleDateFormat(DATE_FORMAT, STORAGE_LOCALE);
            f.setLenient(false);
            Date d = f.parse(dateStr);
            if (d == null) return null;
            Calendar c = Calendar.getInstance();
            c.setTime(d);
            return c;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * True if {@code date} lies within [start, end]. A null/empty bound is treated as open.
     * yyyy-MM-dd strings in ASCII digits compare correctly lexicographically.
     */
    public static boolean isWithinRange(String date, String start, String end) {
        if (date == null) return false;
        if (start != null && !start.isEmpty() && date.compareTo(start) < 0) return false;
        if (end != null && !end.isEmpty() && date.compareTo(end) > 0) return false;
        return true;
    }

    public static String formatDisplay(String dateStr) {
        Calendar c = parseDate(dateStr);
        if (c == null) return dateStr;
        return new SimpleDateFormat(DISPLAY_FORMAT, Locale.getDefault()).format(c.getTime());
    }

    public static String formatTime12h(String time24) {
        try {
            String[] parts = time24.split(":");
            int hour   = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            String period = (hour < 12) ? "AM" : "PM";
            int display = (hour == 0) ? 12 : (hour <= 12) ? hour : hour - 12;
            return String.format(Locale.getDefault(),
                    "%d:%02d %s", display, minute, period);
        } catch (Exception e) {
            return time24;
        }
    }

    // Returns date N days ago in yyyy-MM-dd format
    public static String getDateNDaysAgo(int days) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -days);
        return formatStorageDate(cal);
    }

    // Returns "Monday", "Tuesday" etc from yyyy-MM-dd
    public static String getDayName(String dateStr) {
        Calendar c = parseDate(dateStr);
        if (c == null) return "";
        return new SimpleDateFormat("EEEE", Locale.getDefault()).format(c.getTime());
    }

    // Returns just the year from yyyy-MM-dd e.g. "2025"
    public static String getYear(String dateStr) {
        if (dateStr == null || dateStr.length() < 4) return "";
        return dateStr.substring(0, 4);
    }
}
