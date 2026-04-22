package com.androidstudio.mediremind.receivers;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.utils.AlarmHelper;
import com.androidstudio.mediremind.utils.DateUtils;
import com.androidstudio.mediremind.utils.NotificationHelper;
import com.androidstudio.mediremind.utils.PrefsManager;
import java.util.concurrent.Executors;

public class NotificationActionReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action  = intent.getAction();
        int    notifId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIF_ID, 0);
        int    medId   = intent.getIntExtra(NotificationHelper.EXTRA_MED_ID,   -1);
        String time    = intent.getStringExtra(NotificationHelper.EXTRA_TIME);
        String name    = intent.getStringExtra(NotificationHelper.EXTRA_MED_NAME);
        String dosage  = intent.getStringExtra(NotificationHelper.EXTRA_DOSAGE);

        // Dismiss the notification
        NotificationHelper.cancelNotification(context, notifId);

        if (NotificationHelper.ACTION_TAKEN.equals(action)) {
            markAsTaken(context, medId, time);
        } else if (NotificationHelper.ACTION_SNOOZE.equals(action)) {
            snooze(context, medId, notifId, name, dosage, time);
        }
    }

    private void markAsTaken(Context context, int medId, String time) {
        if (medId == -1 || time == null) return;
        Executors.newSingleThreadExecutor().execute(() -> {
            String today = DateUtils.today();
            AppDatabase.getInstance(context)
                    .medicineLogDao()
                    .updateStatus(medId, today, time, "taken");
        });
    }

    private void snooze(Context ctx, int medId, int notifId,
                        String name, String dosage, String time) {
        PrefsManager prefs = new PrefsManager(ctx);
        int snoozeMin      = prefs.getSnoozeMinutes();
        long triggerAt     = System.currentTimeMillis() + (snoozeMin * 60_000L);

        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        Intent i = new Intent(ctx, AlarmReceiver.class);
        i.setAction(AlarmHelper.ACTION_ALARM);
        i.putExtra(AlarmHelper.EXTRA_MEDICINE_ID,   medId);
        i.putExtra(AlarmHelper.EXTRA_MEDICINE_NAME, name);
        i.putExtra(AlarmHelper.EXTRA_DOSAGE,        dosage);
        i.putExtra(AlarmHelper.EXTRA_TIME,          time);
        i.putExtra(AlarmHelper.EXTRA_TIME_INDEX,    0);

        PendingIntent pi = PendingIntent.getBroadcast(
                ctx, notifId + 100, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        } else {
            am.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        }
    }
}
