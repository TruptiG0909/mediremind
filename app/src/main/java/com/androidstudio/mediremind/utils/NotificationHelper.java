package com.androidstudio.mediremind.utils;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import androidx.core.app.NotificationCompat;
import com.androidstudio.mediremind.R;
import com.androidstudio.mediremind.activities.MainActivity;
import com.androidstudio.mediremind.receivers.NotificationActionReceiver;

public class NotificationHelper {

    // ── Channel IDs ────────────────────────────────────────
    // Both channels are created once in createChannel().
    // AlarmReceiver must ONLY use these constants — never a different string.
    public static final String CHANNEL_MEDICINE = "medicine_channel";
    public static final String CHANNEL_SUMMARY  = "summary_channel";

    public static final String ACTION_TAKEN   = "com.androidstudio.mediremind.ACTION_TAKEN";
    public static final String ACTION_SNOOZE  = "com.androidstudio.mediremind.ACTION_SNOOZE";
    public static final String EXTRA_NOTIF_ID = "notif_id";
    public static final String EXTRA_MED_ID   = "med_id";
    public static final String EXTRA_MED_NAME = "med_name";
    public static final String EXTRA_DOSAGE   = "dosage";
    public static final String EXTRA_TIME     = "time";

    // ── Create channels (call once from Application.onCreate) ──
    public static void createChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        NotificationManager manager =
                ctx.getSystemService(NotificationManager.class);
        if (manager == null) return;

        // ── Medicine reminder channel — sound + vibration ──
        if (manager.getNotificationChannel(CHANNEL_MEDICINE) == null) {
            Uri alarmSound = RingtoneManager.getDefaultUri(
                    RingtoneManager.TYPE_ALARM);
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();

            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_MEDICINE,
                    "Medicine Reminders",
                    NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Alerts for medicine reminder times");
            ch.setSound(alarmSound, attrs);
            ch.enableVibration(true);
            ch.setVibrationPattern(new long[]{0, 500, 200, 500});
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            manager.createNotificationChannel(ch);
        }

        // ── Daily summary channel — completely silent ──────
        if (manager.getNotificationChannel(CHANNEL_SUMMARY) == null) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_SUMMARY,
                    "Daily Summary",
                    NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription("Silent daily medicine summary");
            ch.setSound(null, null);
            ch.enableVibration(false);
            manager.createNotificationChannel(ch);
        }
    }

    // ── Medicine reminder notification ────────────────────
    public static void showMedicineNotification(Context ctx,
                                                int medicineId,
                                                String medicineName,
                                                String dosage,
                                                String time,
                                                boolean soundEnabled,
                                                boolean vibrationEnabled) {
        int notifId = Math.abs(medicineId * 1000
                + (time != null ? time.hashCode() : 0));

        // Tap → open app
        Intent openIntent = new Intent(ctx, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent openPi = PendingIntent.getActivity(
                ctx, notifId, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // "Mark as Taken" button
        Intent takenIntent = new Intent(ctx, NotificationActionReceiver.class);
        takenIntent.setAction(ACTION_TAKEN);
        takenIntent.putExtra(EXTRA_NOTIF_ID, notifId);
        takenIntent.putExtra(EXTRA_MED_ID,   medicineId);
        takenIntent.putExtra(EXTRA_MED_NAME, medicineName);
        takenIntent.putExtra(EXTRA_DOSAGE,   dosage);
        takenIntent.putExtra(EXTRA_TIME,     time);
        PendingIntent takenPi = PendingIntent.getBroadcast(
                ctx, notifId + 1, takenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // "Snooze" button
        Intent snoozeIntent = new Intent(ctx, NotificationActionReceiver.class);
        snoozeIntent.setAction(ACTION_SNOOZE);
        snoozeIntent.putExtra(EXTRA_NOTIF_ID, notifId);
        snoozeIntent.putExtra(EXTRA_MED_ID,   medicineId);
        snoozeIntent.putExtra(EXTRA_MED_NAME, medicineName);
        snoozeIntent.putExtra(EXTRA_DOSAGE,   dosage);
        snoozeIntent.putExtra(EXTRA_TIME,     time);
        PendingIntent snoozePi = PendingIntent.getBroadcast(
                ctx, notifId + 2, snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String timeFormatted = (time != null) ? DateUtils.formatTime12h(time) : "";

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(ctx, CHANNEL_MEDICINE)
                        // setSmallIcon is MANDATORY — missing it silently drops notification
                        .setSmallIcon(R.drawable.ic_pill)
                        .setContentTitle("💊 Time for your medicine!")
                        .setContentText(medicineName + "  ·  " + dosage)
                        .setStyle(new NotificationCompat.BigTextStyle()
                                .bigText("Medicine: " + medicineName
                                        + "\nDosage:    " + dosage
                                        + "\nTime:       " + timeFormatted))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_ALARM)
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        .setAutoCancel(true)
                        .setContentIntent(openPi)
                        .addAction(R.drawable.ic_check,  "✔ Taken",  takenPi)
                        .addAction(R.drawable.ic_snooze, "⏱ Snooze", snoozePi);

        // Per-notification sound (supplements channel sound on older API)
        if (soundEnabled) {
            builder.setSound(RingtoneManager.getDefaultUri(
                    RingtoneManager.TYPE_ALARM));
        } else {
            builder.setSound(null);
        }

        // Per-notification vibration
        if (vibrationEnabled) {
            builder.setVibrate(new long[]{0, 500, 200, 500});
        } else {
            builder.setVibrate(null);
        }

        NotificationManager mgr = (NotificationManager)
                ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (mgr == null) return;

        mgr.notify(notifId, builder.build());

        // Extra vibrator call (some devices ignore builder vibration)
        if (vibrationEnabled) {
            doVibrate(ctx);
        }
    }

    // ── Daily summary — silent ────────────────────────────
    public static void showDailySummary(Context ctx,
                                        int taken, int missed, int pending) {
        Intent intent = new Intent(ctx, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(
                ctx, 9999, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String body = "✅ Taken: " + taken
                + "   ❌ Missed: " + missed
                + "   ⏳ Pending: " + pending;

        Notification notif = new NotificationCompat.Builder(ctx, CHANNEL_SUMMARY)
                .setSmallIcon(R.drawable.ic_pill)
                .setContentTitle("📊 Daily Medicine Summary")
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setSound(null)
                .setVibrate(null)
                .build();

        NotificationManager mgr = (NotificationManager)
                ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (mgr != null) mgr.notify(9999, notif);
    }

    public static void cancelNotification(Context ctx, int notifId) {
        NotificationManager mgr = (NotificationManager)
                ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (mgr != null) mgr.cancel(notifId);
    }

    private static void doVibrate(Context ctx) {
        Vibrator v = (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
        if (v == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createWaveform(
                    new long[]{0, 500, 200, 500}, -1));
        } else {
            v.vibrate(new long[]{0, 500, 200, 500}, -1);
        }
    }
}
