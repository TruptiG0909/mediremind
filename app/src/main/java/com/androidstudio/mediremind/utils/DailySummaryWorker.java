package com.androidstudio.mediremind.utils;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.models.MedicineLog;

public class DailySummaryWorker extends Worker {

    public DailySummaryWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            Context ctx    = getApplicationContext();
            AppDatabase db = AppDatabase.getInstance(ctx);
            String today   = DateUtils.today();

            int taken   = db.medicineLogDao().getTakenCountForDate(today);
            int missed  = db.medicineLogDao().getMissedCountForDate(today);
            int pending = db.medicineLogDao().getPendingCountForDate(today);
            int total   = taken + missed + pending;

            PrefsManager prefs = new PrefsManager(ctx);

            // ── Show notification ──────────────────────────
            if (prefs.isDailySummaryOn()) {
                NotificationHelper.showDailySummary(ctx, taken, missed, pending);
            }

            // ── Save summary as a history log entry ────────
            // Only save if there were actually scheduled medicines
            if (total > 0) {
                MedicineLog summaryLog = new MedicineLog();
                summaryLog.setMedicineId(-1);  // -1 = summary entry
                summaryLog.setMedicineName("📊 Daily Summary");
                summaryLog.setDosage("Taken: " + taken
                        + "  Missed: " + missed
                        + "  Pending: " + pending);
                summaryLog.setScheduledDate(today);
                summaryLog.setScheduledTime("21:00");
                // status = "taken" if all doses taken, "missed" if any missed, else "pending"
                if (missed > 0)      summaryLog.setStatus("missed");
                else if (taken == total) summaryLog.setStatus("taken");
                else                 summaryLog.setStatus("pending");

                db.medicineLogDao().insert(summaryLog);
            }

            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.failure();
        }
    }
}
