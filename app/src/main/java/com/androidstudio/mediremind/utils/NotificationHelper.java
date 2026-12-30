package com.androidstudio.mediremind.utils;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import com.androidstudio.mediremind.R;
import com.androidstudio.mediremind.activities.MainActivity;
import com.androidstudio.mediremind.receivers.NotificationActionReceiver;

public class NotificationHelper {

    // ── Channel IDs ────────────────────────────────────────
    // Both channels are created once in createChannel().
    // AlarmReceiver must ONLY use these constants — never a different string.
    public static final String CHANNEL_MEDICINE = "medicine_channel";            // sound + vibration
    // On Android 8+ sound/vibration are controlled by the CHANNEL, not the builder,
    // so the in-app Sound / Vibration toggles need a channel per combination.
    public static final String CHANNEL_MEDICINE_NO_SOUND   = "medicine_channel_no_sound";
    public static final String CHANNEL_MEDICINE_NO_VIBRATE = "medicine_channel_no_vibrate";
    public static final String CHANNEL_MEDICINE_SILENT     = "medicine_channel_silent";
    public static final String CHANNEL_SUMMARY  = "summary_channel";

    public static final String ACTION_TAKEN   = "com.androidstudio.mediremind.ACTION_TAKEN";
    public static final String ACTION_SNOOZE  = "com.androidstudio.mediremind.ACTION_SNOOZE";
    public static final String EXTRA_NOTIF_ID = "notif_id";
    public static final String EXTRA_MED_ID   = "med_id";
    public static final String EXTRA_MED_NAME = "med_name";
    public static final String EXTRA_DOSAGE   = "dosage";
    public static final String EXTRA_TIME     = "time";

    private static final long[] VIBRATION_PATTERN = {0, 500, 200, 500};
    private static final int SUMMARY_NOTIF_ID = 9999;

    // ── Create channels (call once from Application.onCreate) ──
    public static void createChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        NotificationManager manager = ctx.getSystemService(NotificationManager.class);
        if (manager == null) return;

        createMedicineChannel(manager, CHANNEL_MEDICINE,
                "Medicine Reminders", true, true);
        createMedicineChannel(manager, CHANNEL_MEDICINE_NO_SOUND,
                "Medicine Reminders (vibrate only)", false, true);
        createMedicineChannel(manager, CHANNEL_MEDICINE_NO_VIBRATE,
                "Medicine Reminders (sound only)", true, false);
        createMedicineChannel(manager, CHANNEL_MEDICINE_SILENT,
                "Medicine Reminders (silent)", false, false);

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

    private static void createMedicineChannel(NotificationManager manager, String id,
                                              String name, boolean sound, boolean vibrate) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        if (manager.getNotificationChannel(id) != null) return;

        NotificationChannel ch = new NotificationChannel(
                id, name, NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Alerts for medicine reminder times");
        if (sound) {
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            ch.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), attrs);
        } else {
            ch.setSound(null, null);
        }
        ch.enableVibration(vibrate);
        if (vibrate) ch.setVibrationPattern(VIBRATION_PATTERN);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        manager.createNotificationChannel(ch);
    }

    private static String medicineChannelFor(boolean sound, boolean vibrate) {
        if (sound && vibrate) return CHANNEL_MEDICINE;
        if (sound)            return CHANNEL_MEDICINE_NO_VIBRATE;
        if (vibrate)          return CHANNEL_MEDICINE_NO_SOUND;
        return CHANNEL_MEDICINE_SILENT;
    }

    /**
     * Stable, collision-free notification id per medicine + "HH:mm" slot.
     * (The old {@code medicineId * 1000 + time.hashCode()} could overflow and collide.)
     */
    public static int notificationId(int medicineId, String time) {
        int hhmm = 0;
        try {
            String[] p = time.split(":");
            hhmm = Integer.parseInt(p[0].trim()) * 100 + Integer.parseInt(p[1].trim());
        } catch (Exception ignored) { }
        return medicineId * 10000 + hhmm;
    }

    /** On Android 13+ notify() silently does nothing without POST_NOTIFICATIONS. */
    private static boolean canPostNotifications(Context ctx) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                        == PackageManager.PERMISSION_GRANTED;
    }

    // ── Medicine reminder notification ────────────────────
    public static void showMedicineNotification(Context ctx,
                                                int medicineId,
                                                String medicineName,
                                                String dosage,
                                                String time,
                                                boolean soundEnabled,
                                                boolean vibrationEnabled) {
        if (!canPostNotifications(ctx)) return;
        int notifId = notificationId(medicineId, time);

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
                ctx, notifId, takenIntent,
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
                ctx, notifId, snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String timeFormatted = (time != null) ? DateUtils.formatTime12h(time) : "";

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(ctx,
                        medicineChannelFor(soundEnabled, vibrationEnabled))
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

        // Pre-O fallback only (minSdk is 26, so the channel normally decides).
        builder.setSound(soundEnabled
                ? RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) : null);
        builder.setVibrate(vibrationEnabled ? VIBRATION_PATTERN : null);

        NotificationManager mgr = (NotificationManager)
                ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (mgr == null) return;

        // The channel vibrates on its own; the old extra Vibrator call caused a double buzz
        // and ignored the user's vibration setting on devices where it mattered.
        mgr.notify(notifId, builder.build());
    }

    // ── Daily summary — silent ────────────────────────────
    public static void showDailySummary(Context ctx,
                                        int taken, int missed, int pending) {
        if (!canPostNotifications(ctx)) return;
        Intent intent = new Intent(ctx, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(
                ctx, SUMMARY_NOTIF_ID, intent,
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
        if (mgr != null) mgr.notify(SUMMARY_NOTIF_ID, notif);
    }

    public static void cancelNotification(Context ctx, int notifId) {
        NotificationManager mgr = (NotificationManager)
                ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (mgr != null) mgr.cancel(notifId);
    }

}
