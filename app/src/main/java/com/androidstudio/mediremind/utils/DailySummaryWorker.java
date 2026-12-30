package com.androidstudio.mediremind.utils;

import android.content.Context;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.database.MedicineLogDao;
import com.androidstudio.mediremind.models.MedicineLog;

public class DailySummaryWorker extends Worker {

    public DailySummaryWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            Context ctx        = getApplicationContext();
            MedicineLogDao dao = AppDatabase.getInstance(ctx).medicineLogDao();
            String today       = DateUtils.today();

            // Nothing else ever set "missed": doses still pending from previous days were missed.
            dao.markPendingAsMissedBefore(today);

            int taken   = dao.getTakenCountForDate(today);
            int missed  = dao.getMissedCountForDate(today);
            int pending = dao.getPendingCountForDate(today);
            int total   = taken + missed + pending;

            PrefsManager prefs = new PrefsManager(ctx);

            // ── Show notification ──────────────────────────
            if (prefs.isDailySummaryOn()) {
                NotificationHelper.showDailySummary(ctx, taken, missed, pending);
            }

            // ── Save summary as a history log entry ────────
            // Replace any earlier summary for today (worker retries / re-runs used to duplicate it).
            dao.deleteSummaryForDate(today);
            if (total > 0) {
                MedicineLog summaryLog = new MedicineLog();
                summaryLog.setMedicineId(MedicineLogDao.SUMMARY_MEDICINE_ID);
                summaryLog.setMedicineName("📊 Daily Summary");
                summaryLog.setDosage("Taken: " + taken
                        + "  Missed: " + missed
                        + "  Pending: " + pending);
                summaryLog.setScheduledDate(today);
                summaryLog.setScheduledTime("21:00");
                // status = "taken" if all doses taken, "missed" if any missed, else "pending"
                if (missed > 0)          summaryLog.setStatus("missed");
                else if (taken == total) summaryLog.setStatus("taken");
                else                     summaryLog.setStatus("pending");

                dao.insert(summaryLog);
            }

            return Result.success();
        } catch (Exception e) {
            Log.e("DailySummaryWorker", "Daily summary failed", e);
            return Result.retry();
        }
    }
}
