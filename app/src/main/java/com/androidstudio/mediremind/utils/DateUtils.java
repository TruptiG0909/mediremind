package com.androidstudio.mediremind.utils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class DateUtils {

    public static final String DATE_FORMAT    = "yyyy-MM-dd";
    public static final String DISPLAY_FORMAT = "dd MMM yyyy"; // shows year always

    public static String today() {
        return new SimpleDateFormat(DATE_FORMAT, Locale.getDefault())
                .format(new Date());
    }

    public static String formatDisplay(String dateStr) {
        try {
            Date d = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault())
                    .parse(dateStr);
            return new SimpleDateFormat(DISPLAY_FORMAT, Locale.getDefault())
                    .format(d);
        } catch (Exception e) {
            return dateStr;
        }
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
        return new SimpleDateFormat(DATE_FORMAT, Locale.getDefault())
                .format(cal.getTime());
    }

    // Returns "Monday", "Tuesday" etc from yyyy-MM-dd
    public static String getDayName(String dateStr) {
        try {
            Date d = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault())
                    .parse(dateStr);
            return new SimpleDateFormat("EEEE", Locale.getDefault()).format(d);
        } catch (Exception e) {
            return "";
        }
    }

    // Returns just the year from yyyy-MM-dd e.g. "2025"
    public static String getYear(String dateStr) {
        if (dateStr == null || dateStr.length() < 4) return "";
        return dateStr.substring(0, 4);
    }
}
