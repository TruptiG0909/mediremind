package com.androidstudio.mediremind.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.models.Medicine;
import com.androidstudio.mediremind.utils.AlarmHelper;
import java.util.List;
import java.util.concurrent.Executors;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        // Alarms are wiped on reboot — reschedule all active medicines
        Executors.newSingleThreadExecutor().execute(() -> {
            List<Medicine> medicines =
                    AppDatabase.getInstance(context).medicineDao().getActiveMedicines();
            for (Medicine m : medicines) {
                AlarmHelper.scheduleAlarms(context, m);
            }
        });
    }
}
