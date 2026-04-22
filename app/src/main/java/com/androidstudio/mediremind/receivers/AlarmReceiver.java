package com.androidstudio.mediremind.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.models.MedicineLog;
import com.androidstudio.mediremind.utils.AlarmHelper;
import com.androidstudio.mediremind.utils.DateUtils;
import com.androidstudio.mediremind.utils.NotificationHelper;
import com.androidstudio.mediremind.utils.PrefsManager;
import java.util.List;
import java.util.concurrent.Executors;

public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {

        // Only handle our own alarm action
        if (!AlarmHelper.ACTION_ALARM.equals(intent.getAction())) return;

        int    medicineId   = intent.getIntExtra(AlarmHelper.EXTRA_MEDICINE_ID,   -1);
        String medicineName = intent.getStringExtra(AlarmHelper.EXTRA_MEDICINE_NAME);
        String dosage       = intent.getStringExtra(AlarmHelper.EXTRA_DOSAGE);
        String time         = intent.getStringExtra(AlarmHelper.EXTRA_TIME);
        int    timeIndex    = intent.getIntExtra(AlarmHelper.EXTRA_TIME_INDEX,     0);

        if (medicineId == -1 || time == null) return;

        android.util.Log.d("ALARM_DEBUG",
                "Fired → medicine=" + medicineName + "  time=" + time);

        // ── 1. Read user settings ──────────────────────────
        PrefsManager prefs = new PrefsManager(context);

        // ── 2. Show notification via NotificationHelper ────
        // NotificationHelper already creates channels and handles
        // sound/vibration settings correctly.
        // Do NOT create a second channel here — that was the bug.
        if (prefs.isNotificationsOn()) {
            NotificationHelper.showMedicineNotification(
                    context,
                    medicineId,
                    medicineName,
                    dosage,
                    time,
                    prefs.isSoundEnabled(),
                    prefs.isVibrationEnabled());
        }

        // ── 3. Reschedule for TOMORROW (one-shot chain) ────
        AlarmHelper.scheduleNextDay(
                context, medicineId, medicineName, dosage, time, timeIndex);

        // ── 4. Write pending log to DB (background thread) ─
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(context);
            String today   = DateUtils.today();

            // Avoid duplicate log for same medicine + time + date
            List<MedicineLog> existing =
                    db.medicineLogDao().getLogsByDateSync(today);
            boolean alreadyLogged = false;
            for (MedicineLog log : existing) {
                if (log.getMedicineId() == medicineId
                        && time.equals(log.getScheduledTime())) {
                    alreadyLogged = true;
                    break;
                }
            }
            if (!alreadyLogged) {
                MedicineLog log = new MedicineLog();
                log.setMedicineId(medicineId);
                log.setMedicineName(medicineName);
                log.setDosage(dosage);
                log.setScheduledTime(time);
                log.setScheduledDate(today);
                log.setStatus("pending");
                db.medicineLogDao().insert(log);
            }
        });
    }
}
