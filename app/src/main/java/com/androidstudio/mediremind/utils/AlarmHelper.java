package com.androidstudio.mediremind.utils;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import com.androidstudio.mediremind.models.Medicine;
import com.androidstudio.mediremind.receivers.AlarmReceiver;

import java.util.Calendar;
import java.util.List;

public class AlarmHelper {

    private static final String TAG = "ALARM_DEBUG";

    public static final String EXTRA_MEDICINE_ID   = "medicine_id";
    public static final String EXTRA_MEDICINE_NAME = "medicine_name";
    public static final String EXTRA_DOSAGE        = "dosage";
    public static final String EXTRA_TIME          = "time";
    public static final String EXTRA_TIME_INDEX    = "time_index";

    public static final String ACTION_ALARM =
            "com.androidstudio.mediremind.MEDICINE_ALARM";
    /** Separate action so a snooze never replaces/collides with a daily alarm. */
    public static final String ACTION_SNOOZE_ALARM =
            "com.androidstudio.mediremind.MEDICINE_ALARM_SNOOZE";

    /**
     * Upper bound of reminder slots per medicine that we cancel. Request codes reserve
     * 100 slots per medicine; the UI uses at most 3. Cancelling a fixed range means
     * alarms for slots that were REMOVED during an edit are cancelled too.
     */
    private static final int MAX_SLOTS = 10;

    // Schedule all alarms for a medicine (cancels any previous ones first)
    public static void scheduleAlarms(Context ctx, Medicine medicine) {
        cancelAlarms(ctx, medicine.getId());
        if (!medicine.isActive() || medicine.getReminderTimes() == null) return;

        List<String> times = medicine.getReminderTimes();
        for (int i = 0; i < times.size() && i < MAX_SLOTS; i++) {
            scheduleAlarm(ctx, medicine, times.get(i), i);
        }
    }

    /**
     * Schedules the next occurrence of one slot, honouring the medicine's start and
     * end dates. Called on save and again by AlarmReceiver after each firing.
     */
    public static void scheduleAlarm(Context ctx, Medicine medicine, String time, int timeIndex) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        long triggerTime = getNextTriggerTime(time, medicine.getStartDate(), medicine.getEndDate());
        if (triggerTime < 0) {
            // Course finished (or bad time): make sure nothing is left scheduled.
            cancelSingleAlarm(ctx, am, medicine.getId(), timeIndex);
            Log.d(TAG, "Not scheduling " + time + " for medicine " + medicine.getId()
                    + " (outside date range)");
            return;
        }

        PendingIntent pi = buildPendingIntent(ctx, ACTION_ALARM,
                getRequestCode(medicine.getId(), timeIndex),
                medicine.getId(), medicine.getName(), medicine.getDosage(), time, timeIndex);

        setExactAlarm(ctx, am, triggerTime, pi);
        Log.d(TAG, "Scheduled: " + time + " -> " + triggerTime);
    }

    /** One-shot snooze alarm. It does not reschedule the daily chain when it fires. */
    public static void scheduleSnooze(Context ctx, int medicineId, String medicineName,
                                      String dosage, String time, int minutes) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        long triggerAt = System.currentTimeMillis() + minutes * 60_000L;
        PendingIntent pi = buildPendingIntent(ctx, ACTION_SNOOZE_ALARM,
                NotificationHelper.notificationId(medicineId, time),
                medicineId, medicineName, dosage, time, -1);
        setExactAlarm(ctx, am, triggerAt, pi);
    }

    // Cancel ALL alarms of a medicine
    public static void cancelAlarms(Context ctx, Medicine medicine) {
        cancelAlarms(ctx, medicine.getId());
    }

    public static void cancelAlarms(Context ctx, int medicineId) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        for (int i = 0; i < MAX_SLOTS; i++) {
            cancelSingleAlarm(ctx, am, medicineId, i);
        }
    }

    private static void cancelSingleAlarm(Context ctx, AlarmManager am,
                                          int medicineId, int timeIndex) {
        Intent intent = new Intent(ctx, AlarmReceiver.class);
        intent.setAction(ACTION_ALARM);

        PendingIntent pi = PendingIntent.getBroadcast(
                ctx,
                getRequestCode(medicineId, timeIndex),
                intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);

        if (pi != null) {
            am.cancel(pi);
            pi.cancel();
        }
    }

    /**
     * Next time {@code time} occurs strictly after now, no earlier than {@code startDate}
     * and no later than {@code endDate}. Returns -1 if there is no such occurrence.
     */
    static long getNextTriggerTime(String time, String startDate, String endDate) {
        int hour, minute;
        try {
            String[] parts = time.split(":");
            hour   = Integer.parseInt(parts[0].trim());
            minute = Integer.parseInt(parts[1].trim());
        } catch (Exception e) {
            Log.w(TAG, "Invalid reminder time: " + time);
            return -1;
        }

        Calendar cal = Calendar.getInstance();
        setTimeOfDay(cal, hour, minute);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }

        Calendar start = DateUtils.parseDate(startDate);
        if (start != null) {
            setTimeOfDay(start, hour, minute);
            if (start.after(cal)) cal = start;
        }

        if (endDate != null && !endDate.isEmpty()
                && DateUtils.formatStorageDate(cal).compareTo(endDate) > 0) {
            return -1;
        }
        return cal.getTimeInMillis();
    }

    private static void setTimeOfDay(Calendar cal, int hour, int minute) {
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
    }

    private static PendingIntent buildPendingIntent(Context ctx, String action, int requestCode,
                                                    int medicineId, String medicineName,
                                                    String dosage, String time, int timeIndex) {
        Intent intent = new Intent(ctx, AlarmReceiver.class);
        intent.setAction(action);
        intent.putExtra(EXTRA_MEDICINE_ID, medicineId);
        intent.putExtra(EXTRA_MEDICINE_NAME, medicineName);
        intent.putExtra(EXTRA_DOSAGE, dosage);
        intent.putExtra(EXTRA_TIME, time);
        intent.putExtra(EXTRA_TIME_INDEX, timeIndex);

        return PendingIntent.getBroadcast(ctx, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /**
     * Exact alarm when permitted; otherwise falls back to an inexact while-idle alarm
     * instead of crashing with a SecurityException (Android 12+ can revoke the
     * exact-alarm permission).
     */
    private static void setExactAlarm(Context ctx, AlarmManager am, long triggerTime, PendingIntent pi) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pi);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pi);
            }
        } catch (SecurityException e) {
            Log.w(TAG, "Exact alarm not permitted, using inexact alarm", e);
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pi);
        }
    }

    // Unique request code
    public static int getRequestCode(int medicineId, int timeIndex) {
        return medicineId * 100 + timeIndex;
    }
}
