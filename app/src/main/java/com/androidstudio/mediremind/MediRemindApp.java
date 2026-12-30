package com.androidstudio.mediremind;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.receivers.BootReceiver;
import com.androidstudio.mediremind.utils.AppExecutors;
import com.androidstudio.mediremind.utils.DailySummaryWorker;
import com.androidstudio.mediremind.utils.DateUtils;
import com.androidstudio.mediremind.utils.NotificationHelper;
import java.util.Calendar;
import java.util.concurrent.TimeUnit;

public class MediRemindApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // ── Force light mode on ALL phones always ──────────
        // This prevents the DayNight theme from going dark
        // even if the phone's system is in dark mode.
        // No user toggle is shown — app is always light.
        AppCompatDelegate.setDefaultNightMode(
                AppCompatDelegate.MODE_NIGHT_NO);

        NotificationHelper.createChannel(this);
        scheduleDailySummary();
        refreshAlarmsAndLogs();
    }

    /**
     * Alarms are wiped by a force-stop (and may be lost on some OEM ROMs), so re-arm them
     * on every app start. Also roll yesterday's still-pending doses over to "missed".
     */
    private void refreshAlarmsAndLogs() {
        AppExecutors.io().execute(() -> {
            try {
                AppDatabase.getInstance(this).medicineLogDao()
                        .markPendingAsMissedBefore(DateUtils.today());
                BootReceiver.rescheduleAll(this);
            } catch (Exception e) {
                android.util.Log.e("MediRemindApp", "Startup refresh failed", e);
            }
        });
    }

    private void scheduleDailySummary() {
        try {
            Calendar now  = Calendar.getInstance();
            Calendar fire = Calendar.getInstance();
            fire.set(Calendar.HOUR_OF_DAY, 21);
            fire.set(Calendar.MINUTE, 0);
            fire.set(Calendar.SECOND, 0);
            fire.set(Calendar.MILLISECOND, 0);
            if (!fire.after(now)) {
                fire.add(Calendar.DAY_OF_YEAR, 1);
            }

            long delay = fire.getTimeInMillis() - now.getTimeInMillis();

            PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                    DailySummaryWorker.class, 1, TimeUnit.DAYS)
                    .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                    .build();

            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                    "daily_summary",
                    ExistingPeriodicWorkPolicy.KEEP,
                    request);
        } catch (Exception e) {
            android.util.Log.e("MediRemindApp", "Could not schedule daily summary", e);
        }
    }
}
