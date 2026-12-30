package com.androidstudio.mediremind.activities;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.androidstudio.mediremind.R;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.utils.AppExecutors;
import com.androidstudio.mediremind.utils.PrefsManager;

public class SettingsActivity extends AppCompatActivity {

    private PrefsManager prefs;
    private AppDatabase db;

    private Switch swNotifications, swSound, swVibration, swSummary;
    private TextView tvSnooze, tvAppVersion;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = new PrefsManager(this);
        db    = AppDatabase.getInstance(this);

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        bindViews();
        loadPrefs();
        setupListeners();
    }

    private void bindViews() {
        swNotifications = findViewById(R.id.sw_notifications);
        swSound         = findViewById(R.id.sw_sound);
        swVibration     = findViewById(R.id.sw_vibration);
        swSummary       = findViewById(R.id.sw_daily_summary);
        tvSnooze        = findViewById(R.id.tv_snooze_value);
        tvAppVersion    = findViewById(R.id.tv_app_version);
    }

    private void loadPrefs() {
        swNotifications.setChecked(prefs.isNotificationsOn());
        swSound.setChecked(prefs.isSoundEnabled());
        swVibration.setChecked(prefs.isVibrationEnabled());
        swSummary.setChecked(prefs.isDailySummaryOn());
        tvSnooze.setText(prefs.getSnoozeMinutes() + " min");
        tvAppVersion.setText("v" + getVersionName());
    }

    private void setupListeners() {
        swNotifications.setOnCheckedChangeListener((b, v) -> prefs.setNotificationsOn(v));
        swSound        .setOnCheckedChangeListener((b, v) -> prefs.setSoundEnabled(v));
        swVibration    .setOnCheckedChangeListener((b, v) -> prefs.setVibrationEnabled(v));
        swSummary      .setOnCheckedChangeListener((b, v) -> prefs.setDailySummaryOn(v));

        // Snooze duration picker
        findViewById(R.id.row_snooze).setOnClickListener(v -> {
            String[] opts = {"5 min", "10 min", "15 min", "30 min"};
            int[]    vals = {5, 10, 15, 30};
            new AlertDialog.Builder(this)
                    .setTitle("Snooze Duration")
                    .setItems(opts, (d, which) -> {
                        prefs.setSnoozeMinutes(vals[which]);
                        tvSnooze.setText(opts[which]);
                    }).show();
        });

        // Clear history with confirmation
        findViewById(R.id.row_clear_history).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("Clear History")
                        .setMessage("This will permanently delete all medicine logs. Continue?")
                        .setPositiveButton("Clear", (d, w) ->
                                AppExecutors.io().execute(() -> {
                                    db.medicineLogDao().clearAll();
                                    runOnUiThread(() -> Toast.makeText(getApplicationContext(),
                                            "History cleared", Toast.LENGTH_SHORT).show());
                                }))
                        .setNegativeButton("Cancel", null)
                        .show());
    }

    /** Reads versionName from the package instead of a hard-coded string. */
    private String getVersionName() {
        try {
            String v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            return v != null ? v : "";
        } catch (Exception e) {
            return "";
        }
    }
}
