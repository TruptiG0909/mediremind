package com.androidstudio.mediremind.activities;

import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.androidstudio.mediremind.R;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.models.Medicine;
import com.androidstudio.mediremind.utils.AlarmHelper;
import com.androidstudio.mediremind.utils.AppExecutors;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

public class ReminderSetupActivity extends AppCompatActivity {

    private AppDatabase db;
    private Medicine medicine;
    private int medicineId;

    private Switch swMorning, swAfternoon, swNight;
    private Switch swSound, swVibration, swSnooze;
    private TextView tvMedName, tvMedDetail;
    private Button btnSave;

    // Actual times per slot: start with defaults, replaced by the medicine's custom
    // times on load so saving here no longer resets them to 08:00 / 14:00 / 21:00.
    private String morningTime = "08:00", afternoonTime = "14:00", nightTime = "21:00";
    private ImageButton btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reminder_setup);

        db = AppDatabase.getInstance(this);
        medicineId = getIntent().getIntExtra("medicine_id", -1);

        bindViews();
        btnBack.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> saveReminder());

        if (medicineId != -1) loadMedicine();
    }

    private void bindViews() {
        tvMedName   = findViewById(R.id.tv_med_name);
        tvMedDetail = findViewById(R.id.tv_med_detail);
        swMorning   = findViewById(R.id.sw_morning);
        swAfternoon = findViewById(R.id.sw_afternoon);
        swNight     = findViewById(R.id.sw_night);
        swSound     = findViewById(R.id.sw_sound);
        swVibration = findViewById(R.id.sw_vibration);
        swSnooze    = findViewById(R.id.sw_snooze);
        btnSave     = findViewById(R.id.btn_save_reminder);
        btnBack     = findViewById(R.id.btn_back);
    }

    private void loadMedicine() {
        AppExecutors.io().execute(() -> {
            Medicine loaded = db.medicineDao().getMedicineById(medicineId);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || loaded == null) return;
                medicine = loaded;
                tvMedName.setText(medicine.getName());
                tvMedDetail.setText(medicine.getDosage() + " · " + medicine.getType());

                if (medicine.getReminderTimes() != null) {
                    for (String t : medicine.getReminderTimes()) {
                        int h;
                        try { h = Integer.parseInt(t.split(":")[0].trim()); }
                        catch (Exception e) { continue; }
                        if (h < 12)      { morningTime = t;   swMorning.setChecked(true); }
                        else if (h < 18) { afternoonTime = t; swAfternoon.setChecked(true); }
                        else             { nightTime = t;     swNight.setChecked(true); }
                    }
                }
                swSound.setChecked(medicine.isSoundEnabled());
                swVibration.setChecked(medicine.isVibrationEnabled());
            });
        });
    }

    private void saveReminder() {
        if (medicine == null) return;

        TreeSet<String> timeSet = new TreeSet<>();
        if (swMorning.isChecked())   timeSet.add(morningTime);
        if (swAfternoon.isChecked()) timeSet.add(afternoonTime);
        if (swNight.isChecked())     timeSet.add(nightTime);
        List<String> times = new ArrayList<>(timeSet);
        if (times.isEmpty()) {
            Toast.makeText(this, "Please select at least one reminder time",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        medicine.setReminderTimes(times);
        medicine.setSoundEnabled(swSound.isChecked());
        medicine.setVibrationEnabled(swVibration.isChecked());

        final Medicine toSave = medicine;
        AppExecutors.io().execute(() -> {
            db.medicineDao().update(toSave);
            // scheduleAlarms() cancels all slots first, including ones just switched off.
            AlarmHelper.scheduleAlarms(getApplicationContext(), toSave);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(this, "Reminders updated!", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }
}