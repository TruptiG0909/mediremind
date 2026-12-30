package com.androidstudio.mediremind.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.database.MedicineLogDao;
import com.androidstudio.mediremind.models.Medicine;
import com.androidstudio.mediremind.models.MedicineLog;
import com.androidstudio.mediremind.utils.AlarmHelper;
import com.androidstudio.mediremind.utils.AppExecutors;
import com.androidstudio.mediremind.utils.DateUtils;
import com.androidstudio.mediremind.utils.NotificationHelper;
import com.androidstudio.mediremind.utils.PrefsManager;

public class AlarmReceiver extends BroadcastReceiver {

    private static final String TAG = "ALARM_DEBUG";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        boolean isSnooze = AlarmHelper.ACTION_SNOOZE_ALARM.equals(action);
        if (!isSnooze && !AlarmHelper.ACTION_ALARM.equals(action)) return;

        int    medicineId = intent.getIntExtra(AlarmHelper.EXTRA_MEDICINE_ID, -1);
        String time       = intent.getStringExtra(AlarmHelper.EXTRA_TIME);
        int    timeIndex  = intent.getIntExtra(AlarmHelper.EXTRA_TIME_INDEX, 0);
        if (medicineId == -1 || time == null) return;

        Log.d(TAG, "Fired → medicine=" + medicineId + " time=" + time + " snooze=" + isSnooze);

        // Keep the receiver alive until the DB work below completes; a bare executor
        // thread can be killed as soon as onReceive() returns.
        final Context appCtx = context.getApplicationContext();
        final PendingResult result = goAsync();
        AppExecutors.io().execute(() -> {
            try {
                handleAlarm(appCtx, medicineId, time, timeIndex, isSnooze);
            } catch (Exception e) {
                Log.e(TAG, "Failed to handle alarm", e);
            } finally {
                result.finish();
            }
        });
    }

    private void handleAlarm(Context ctx, int medicineId, String time,
                             int timeIndex, boolean isSnooze) {
        AppDatabase db = AppDatabase.getInstance(ctx);
        Medicine medicine = db.medicineDao().getMedicineById(medicineId);

        // Deleted / deactivated medicine (e.g. a leftover snooze): do nothing.
        if (medicine == null || !medicine.isActive()) return;

        if (!isSnooze) {
            // Stale alarm for a time slot that no longer exists after an edit.
            if (medicine.getReminderTimes() == null || !medicine.getReminderTimes().contains(time)) {
                return;
            }
            // Re-arm this slot's next occurrence (honours start/end date).
            // Snooze alarms must NOT do this: they used to overwrite slot 0's alarm.
            AlarmHelper.scheduleAlarm(ctx, medicine, time, timeIndex);
        }

        String today = DateUtils.today();
        if (!DateUtils.isWithinRange(today, medicine.getStartDate(), medicine.getEndDate())) {
            return;
        }

        // Write the pending log BEFORE notifying so the "Taken" action always finds it.
        MedicineLogDao logDao = db.medicineLogDao();
        MedicineLog existing = logDao.findLog(medicineId, today, time);
        if (existing == null) {
            MedicineLog log = new MedicineLog();
            log.setMedicineId(medicineId);
            log.setMedicineName(medicine.getName());
            log.setDosage(medicine.getDosage());
            log.setScheduledTime(time);
            log.setScheduledDate(today);
            log.setStatus("pending");
            logDao.insert(log);
        } else if ("taken".equals(existing.getStatus())) {
            return; // already taken — don't nag
        }

        PrefsManager prefs = new PrefsManager(ctx);
        if (prefs.isNotificationsOn()) {
            NotificationHelper.showMedicineNotification(
                    ctx,
                    medicineId,
                    medicine.getName(),
                    medicine.getDosage(),
                    time,
                    prefs.isSoundEnabled() && medicine.isSoundEnabled(),
                    prefs.isVibrationEnabled() && medicine.isVibrationEnabled());
        }
    }
}
