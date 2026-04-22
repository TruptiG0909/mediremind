package com.androidstudio.mediremind.utils;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.androidstudio.mediremind.models.Medicine;
import com.androidstudio.mediremind.receivers.AlarmReceiver;

import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

public class AlarmHelper {

    public static final String EXTRA_MEDICINE_ID   = "medicine_id";
    public static final String EXTRA_MEDICINE_NAME = "medicine_name";
    public static final String EXTRA_DOSAGE        = "dosage";
    public static final String EXTRA_TIME          = "time";
    public static final String EXTRA_TIME_INDEX    = "time_index";

    public static final String ACTION_ALARM =
            "com.androidstudio.mediremind.MEDICINE_ALARM";

    // Schedule all alarms for a medicine
    public static void scheduleAlarms(Context ctx, Medicine medicine) {
        if (medicine.getReminderTimes() == null) return;

        List<String> times = medicine.getReminderTimes();

        for (int i = 0; i < times.size(); i++) {
            scheduleAlarm(ctx, medicine, times.get(i), i);
        }
    }

    // Schedule single alarm
    public static void scheduleAlarm(Context ctx,
                                     Medicine medicine,
                                     String time,
                                     int timeIndex) {

        AlarmManager am =
                (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        // Cancel existing alarm first (important)
        cancelSingleAlarm(ctx, am, medicine.getId(), timeIndex);

        long triggerTime = getNextTriggerTime(time);

        PendingIntent pi = buildPendingIntent(
                ctx,
                medicine.getId(),
                medicine.getName(),
                medicine.getDosage(),
                time,
                timeIndex
        );

        setExactAlarm(am, triggerTime, pi);

        // Debug log
        android.util.Log.d("ALARM_DEBUG",
                "Scheduled: " + time + " -> " + triggerTime);
    }

    // Schedule next day (called after alarm fires)
    public static void scheduleNextDay(Context ctx,
                                       int medicineId,
                                       String medicineName,
                                       String dosage,
                                       String time,
                                       int timeIndex) {

        AlarmManager am =
                (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        long triggerTime = getNextDayTriggerTime(time);

        PendingIntent pi = buildPendingIntent(
                ctx,
                medicineId,
                medicineName,
                dosage,
                time,
                timeIndex
        );

        setExactAlarm(am, triggerTime, pi);
    }

    // Cancel ALL alarms
    public static void cancelAlarms(Context ctx, Medicine medicine) {

        if (medicine.getReminderTimes() == null) return;

        AlarmManager am =
                (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        List<String> times = medicine.getReminderTimes();

        for (int i = 0; i < times.size(); i++) {
            cancelSingleAlarm(ctx, am, medicine.getId(), i);
        }
    }

    // Cancel single alarm
    private static void cancelSingleAlarm(Context ctx,
                                          AlarmManager am,
                                          int medicineId,
                                          int timeIndex) {

        Intent intent = new Intent(ctx, AlarmReceiver.class);
        intent.setAction(ACTION_ALARM);

        PendingIntent pi = PendingIntent.getBroadcast(
                ctx,
                getRequestCode(medicineId, timeIndex),
                intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );

        if (pi != null) {
            am.cancel(pi);
            pi.cancel();
        }
    }

    // Get next trigger time (today or tomorrow)
    private static long getNextTriggerTime(String time) {

        String[] parts = time.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        Calendar cal = Calendar.getInstance(TimeZone.getDefault());
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        // If time already passed → schedule tomorrow
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }

        return cal.getTimeInMillis();
    }
    // Force next day trigger
    private static long getNextDayTriggerTime(String time) {

        String[] parts = time.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        Calendar cal = Calendar.getInstance(TimeZone.getDefault());
        cal.add(Calendar.DAY_OF_YEAR, 1);

        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        return cal.getTimeInMillis();
    }

    // Build PendingIntent (unique per alarm)
    private static PendingIntent buildPendingIntent(Context ctx,
                                                    int medicineId,
                                                    String medicineName,
                                                    String dosage,
                                                    String time,
                                                    int timeIndex) {

        Intent intent = new Intent(ctx, AlarmReceiver.class);
        intent.setAction(ACTION_ALARM);

        intent.putExtra(EXTRA_MEDICINE_ID, medicineId);
        intent.putExtra(EXTRA_MEDICINE_NAME, medicineName);
        intent.putExtra(EXTRA_DOSAGE, dosage);
        intent.putExtra(EXTRA_TIME, time);
        intent.putExtra(EXTRA_TIME_INDEX, timeIndex);

        return PendingIntent.getBroadcast(
                ctx,
                getRequestCode(medicineId, timeIndex),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    // Set exact alarm (reliable)
    private static void setExactAlarm(AlarmManager am,
                                      long triggerTime,
                                      PendingIntent pi) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pi
            );
        } else {
            am.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pi
            );
        }
    }

    // Unique request code
    public static int getRequestCode(int medicineId, int timeIndex) {
        return medicineId * 100 + timeIndex;
    }
}