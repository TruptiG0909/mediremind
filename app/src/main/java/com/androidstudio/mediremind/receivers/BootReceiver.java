package com.androidstudio.mediremind.receivers;

import android.app.AlarmManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.models.Medicine;
import com.androidstudio.mediremind.utils.AlarmHelper;
import com.androidstudio.mediremind.utils.AppExecutors;
import java.util.List;

/**
 * Re-arms all alarms whenever they may have been lost or shifted:
 * reboot, app update, manual clock / timezone change, or exact-alarm permission grant.
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (action == null) return;
        switch (action) {
            case Intent.ACTION_BOOT_COMPLETED:
            case Intent.ACTION_MY_PACKAGE_REPLACED:
            case Intent.ACTION_TIME_CHANGED:
            case Intent.ACTION_TIMEZONE_CHANGED:
            case AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED:
                break;
            default:
                return;
        }

        final Context appCtx = context.getApplicationContext();
        final PendingResult result = goAsync();
        AppExecutors.io().execute(() -> {
            try {
                rescheduleAll(appCtx);
            } catch (Exception e) {
                Log.e("ALARM_DEBUG", "Failed to reschedule alarms", e);
            } finally {
                result.finish();
            }
        });
    }

    /** Must be called off the main thread. */
    public static void rescheduleAll(Context ctx) {
        List<Medicine> medicines = AppDatabase.getInstance(ctx).medicineDao().getActiveMedicines();
        for (Medicine m : medicines) {
            AlarmHelper.scheduleAlarms(ctx, m);
        }
    }
}
