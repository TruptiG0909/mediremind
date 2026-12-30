package com.androidstudio.mediremind.utils;

import static org.junit.Assert.*;

import com.androidstudio.mediremind.database.Converters;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import org.junit.Test;

public class SchedulingLogicTest {

    private static String dayOffset(int days) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, days);
        return DateUtils.formatStorageDate(c);
    }

    @Test
    public void nextTrigger_isInFuture_whenNoBounds() {
        long t = AlarmHelper.getNextTriggerTime("00:00", null, null);
        assertTrue(t > System.currentTimeMillis());
        assertTrue(t <= System.currentTimeMillis() + 24L * 3600 * 1000);
    }

    @Test
    public void nextTrigger_respectsFutureStartDate() {
        String start = dayOffset(5);
        long t = AlarmHelper.getNextTriggerTime("09:30", start, dayOffset(10));
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        assertEquals(start, DateUtils.formatStorageDate(c));
        assertEquals(9, c.get(Calendar.HOUR_OF_DAY));
        assertEquals(30, c.get(Calendar.MINUTE));
    }

    @Test
    public void nextTrigger_isNegative_afterEndDate() {
        assertEquals(-1, AlarmHelper.getNextTriggerTime("08:00", dayOffset(-10), dayOffset(-1)));
    }

    @Test
    public void dateRange_inclusiveBounds() {
        assertTrue(DateUtils.isWithinRange("2026-01-05", "2026-01-05", "2026-01-10"));
        assertTrue(DateUtils.isWithinRange("2026-01-10", "2026-01-05", "2026-01-10"));
        assertFalse(DateUtils.isWithinRange("2026-01-11", "2026-01-05", "2026-01-10"));
        assertTrue(DateUtils.isWithinRange("2026-01-11", null, ""));
    }

    @Test
    public void formatTime12h_handlesNoonAndMidnight() {
        assertTrue(DateUtils.formatTime12h("00:05").startsWith("12:05"));
        assertTrue(DateUtils.formatTime12h("12:00").endsWith("PM"));
    }

    @Test
    public void converters_returnMutableList() {
        List<String> l = Converters.toList(Converters.fromList(Arrays.asList("08:00", "21:00")));
        assertEquals(Arrays.asList("08:00", "21:00"), l);
        l.add("14:00"); // threw UnsupportedOperationException before the fix
        assertEquals(3, l.size());
    }

    @Test
    public void notificationIds_areDistinctPerSlot() {
        assertNotEquals(NotificationHelper.notificationId(1, "08:00"),
                NotificationHelper.notificationId(1, "08:01"));
        assertNotEquals(NotificationHelper.notificationId(1, "23:59"),
                NotificationHelper.notificationId(2, "00:00"));
    }
}
