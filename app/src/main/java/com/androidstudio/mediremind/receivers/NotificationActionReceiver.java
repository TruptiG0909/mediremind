package com.androidstudio.mediremind.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.database.MedicineLogDao;
import com.androidstudio.mediremind.models.MedicineLog;
import com.androidstudio.mediremind.utils.AlarmHelper;
import com.androidstudio.mediremind.utils.AppExecutors;
import com.androidstudio.mediremind.utils.DateUtils;
import com.androidstudio.mediremind.utils.NotificationHelper;
import com.androidstudio.mediremind.utils.PrefsManager;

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
            markAsTaken(context, medId, name, dosage, time);
        } else if (NotificationHelper.ACTION_SNOOZE.equals(action)) {
            if (medId == -1 || time == null) return;
            int snoozeMin = new PrefsManager(context).getSnoozeMinutes();
            AlarmHelper.scheduleSnooze(context, medId, name, dosage, time, snoozeMin);
        }
    }

    private void markAsTaken(Context context, int medId, String name, String dosage, String time) {
        if (medId == -1 || time == null) return;
        final Context appCtx = context.getApplicationContext();
        final PendingResult result = goAsync();
        AppExecutors.io().execute(() -> {
            try {
                String today = DateUtils.today();
                MedicineLogDao dao = AppDatabase.getInstance(appCtx).medicineLogDao();
                // If the log row is missing (e.g. history was cleared), create it
                // instead of silently dropping the "Taken" tap.
                if (dao.updateStatus(medId, today, time, "taken") == 0) {
                    MedicineLog log = new MedicineLog();
                    log.setMedicineId(medId);
                    log.setMedicineName(name);
                    log.setDosage(dosage);
                    log.setScheduledTime(time);
                    log.setScheduledDate(today);
                    log.setStatus("taken");
                    dao.insert(log);
                }
            } catch (Exception e) {
                Log.e("ALARM_DEBUG", "Failed to mark dose as taken", e);
            } finally {
                result.finish();
            }
        });
    }
}
