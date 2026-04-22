package com.androidstudio.mediremind.activities;

import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.androidstudio.mediremind.R;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.models.Medicine;
import com.androidstudio.mediremind.utils.AlarmHelper;
import java.util.concurrent.Executors;

public class ReminderSetupActivity extends AppCompatActivity {

    private AppDatabase db;
    private Medicine medicine;
    private int medicineId;

    private Switch swMorning, swAfternoon, swNight;
    private Switch swSound, swVibration, swSnooze;
    private TextView tvMedName, tvMedDetail;
    private Button btnSave;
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
        Executors.newSingleThreadExecutor().execute(() -> {
            medicine = db.medicineDao().getMedicineById(medicineId);
            runOnUiThread(() -> {
                if (medicine == null) return;
                tvMedName.setText(medicine.getName());
                tvMedDetail.setText(medicine.getDosage() + " · " + medicine.getType());

                if (medicine.getReminderTimes() != null) {
                    swMorning.setChecked(medicine.getReminderTimes().contains("08:00"));
                    swAfternoon.setChecked(medicine.getReminderTimes().contains("14:00"));
                    swNight.setChecked(medicine.getReminderTimes().contains("21:00"));
                }
                swSound.setChecked(medicine.isSoundEnabled());
                swVibration.setChecked(medicine.isVibrationEnabled());
            });
        });
    }

    private void saveReminder() {
        if (medicine == null) return;

        java.util.List<String> times = new java.util.ArrayList<>();
        if (swMorning.isChecked())   times.add("08:00");
        if (swAfternoon.isChecked()) times.add("14:00");
        if (swNight.isChecked())     times.add("21:00");

        medicine.setReminderTimes(times);
        medicine.setSoundEnabled(swSound.isChecked());
        medicine.setVibrationEnabled(swVibration.isChecked());

        Executors.newSingleThreadExecutor().execute(() -> {
            AlarmHelper.cancelAlarms(this, medicine);
            db.medicineDao().update(medicine);
            AlarmHelper.scheduleAlarms(this, medicine);
            runOnUiThread(() -> {
                Toast.makeText(this, "Reminders updated!", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }
}