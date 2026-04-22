package com.androidstudio.mediremind.activities;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.androidstudio.mediremind.R;
import com.google.android.material.textfield.TextInputEditText;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.models.Medicine;
import com.androidstudio.mediremind.models.MedicineLog;
import com.androidstudio.mediremind.utils.AlarmHelper;
import com.androidstudio.mediremind.utils.DateUtils;
import java.util.*;
import java.util.concurrent.Executors;

public class AddMedicineActivity extends AppCompatActivity {

    private TextInputEditText etName, etDosage;
    private RadioGroup        rgType;
    private TextView          tvStartDate, tvEndDate;
    private CheckBox          cbMorning, cbAfternoon, cbNight;
    private TextView          tvMorningTime, tvAfternoonTime, tvNightTime;
    private Button            btnSave;
    private ImageButton       btnBack;

    private AppDatabase db;
    private Medicine    editingMedicine;
    private int         editingId = -1;

    private String morningTime   = "08:00";
    private String afternoonTime = "14:00";
    private String nightTime     = "21:00";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_medicine);
        db = AppDatabase.getInstance(this);

        bindViews();
        setupDatePickers();
        setupTimePickers();
        btnBack.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> saveMedicine());

        editingId = getIntent().getIntExtra("medicine_id", -1);
        if (editingId != -1) loadForEdit(editingId);
    }

    private void bindViews() {
        etName          = findViewById(R.id.et_medicine_name);
        etDosage        = findViewById(R.id.et_dosage);
        rgType          = findViewById(R.id.rg_type);
        tvStartDate     = findViewById(R.id.tv_start_date);
        tvEndDate       = findViewById(R.id.tv_end_date);
        cbMorning       = findViewById(R.id.cb_morning);
        cbAfternoon     = findViewById(R.id.cb_afternoon);
        cbNight         = findViewById(R.id.cb_night);
        tvMorningTime   = findViewById(R.id.tv_morning_time);
        tvAfternoonTime = findViewById(R.id.tv_afternoon_time);
        tvNightTime     = findViewById(R.id.tv_night_time);
        btnSave         = findViewById(R.id.btn_save);
        btnBack         = findViewById(R.id.btn_back);

        Calendar cal = Calendar.getInstance();
        tvStartDate.setText(formatDate(cal));
        cal.add(Calendar.DAY_OF_YEAR, 7);
        tvEndDate.setText(formatDate(cal));

        tvMorningTime.setText(format12h(morningTime));
        tvAfternoonTime.setText(format12h(afternoonTime));
        tvNightTime.setText(format12h(nightTime));
    }

    private void setupDatePickers() {
        tvStartDate.setOnClickListener(v -> showDatePicker(tvStartDate));
        tvEndDate.setOnClickListener(v   -> showDatePicker(tvEndDate));
    }

    private void showDatePicker(TextView target) {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (view, y, m, d) -> {
            Calendar p = Calendar.getInstance();
            p.set(y, m, d);
            target.setText(formatDate(p));
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH),
                c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void setupTimePickers() {
        tvMorningTime.setOnClickListener(v -> pickTime(morningTime, (h, m) -> {
            morningTime = fmt24(h, m);
            tvMorningTime.setText(format12h(morningTime));
            cbMorning.setChecked(true);
        }));
        tvAfternoonTime.setOnClickListener(v -> pickTime(afternoonTime, (h, m) -> {
            afternoonTime = fmt24(h, m);
            tvAfternoonTime.setText(format12h(afternoonTime));
            cbAfternoon.setChecked(true);
        }));
        tvNightTime.setOnClickListener(v -> pickTime(nightTime, (h, m) -> {
            nightTime = fmt24(h, m);
            tvNightTime.setText(format12h(nightTime));
            cbNight.setChecked(true);
        }));
    }

    interface TimeCallback { void onTimeSet(int h, int m); }

    private void pickTime(String current, TimeCallback cb) {
        String[] p = current.split(":");
        new TimePickerDialog(this,
                (view, h, m) -> cb.onTimeSet(h, m),
                Integer.parseInt(p[0]), Integer.parseInt(p[1]),
                false).show(); // false = 12h AM/PM picker
    }

    private void saveMedicine() {
        String name   = etName.getText()   != null ? etName.getText().toString().trim()   : "";
        String dosage = etDosage.getText() != null ? etDosage.getText().toString().trim() : "";

        if (name.isEmpty())   { etName.setError("Enter medicine name");  etName.requestFocus();   return; }
        if (dosage.isEmpty()) { etDosage.setError("Enter dosage");        etDosage.requestFocus(); return; }

        String type = "Tablet";
        int typeId  = rgType.getCheckedRadioButtonId();
        if      (typeId == R.id.rb_syrup)     type = "Syrup";
        else if (typeId == R.id.rb_injection) type = "Injection";

        List<String> times = new ArrayList<>();
        if (cbMorning.isChecked())   times.add(morningTime);
        if (cbAfternoon.isChecked()) times.add(afternoonTime);
        if (cbNight.isChecked())     times.add(nightTime);
        Collections.sort(times);

        if (times.isEmpty()) {
            Toast.makeText(this,
                    "Please select at least one reminder time",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Medicine medicine = (editingMedicine != null) ? editingMedicine : new Medicine();
        medicine.setName(name);
        medicine.setDosage(dosage);
        medicine.setType(type);
        medicine.setStartDate(tvStartDate.getText().toString());
        medicine.setEndDate(tvEndDate.getText().toString());
        medicine.setReminderTimes(times);
        medicine.setSoundEnabled(true);
        medicine.setVibrationEnabled(true);
        medicine.setActive(true);

        final String finalDosage = dosage;
        final List<String> finalTimes = times;

        Executors.newSingleThreadExecutor().execute(() -> {
            int id;
            if (editingMedicine != null) {
                // IMPORTANT: cancel OLD alarms BEFORE updating
                AlarmHelper.cancelAlarms(this, editingMedicine);
                db.medicineDao().update(medicine);
                id = medicine.getId();
            } else {
                long newId = db.medicineDao().insert(medicine);
                medicine.setId((int) newId);
                id = (int) newId;
            }

            // Schedule new exact alarms AFTER DB write
            AlarmHelper.scheduleAlarms(this, medicine);

            // ── Create pending log entries for today ───────────
            // This fixes stats (Total/Taken/Pending) on other phones.
            // Without this, stats show 0 until the first alarm fires.
            String today = DateUtils.today();
            for (String t : finalTimes) {
                // Only insert if not already logged today for this slot
                List<MedicineLog> existing =
                        db.medicineLogDao().getLogsByDateSync(today);
                boolean exists = false;
                for (MedicineLog log : existing) {
                    if (log.getMedicineId() == id && t.equals(log.getScheduledTime())) {
                        exists = true;
                        break;
                    }
                }
                if (!exists) {
                    MedicineLog log = new MedicineLog();
                    log.setMedicineId(id);
                    log.setMedicineName(name);
                    log.setDosage(finalDosage);
                    log.setScheduledTime(t);
                    log.setScheduledDate(today);
                    log.setStatus("pending");
                    db.medicineLogDao().insert(log);
                }
            }

            runOnUiThread(() -> {
                Toast.makeText(this,
                        editingMedicine != null
                                ? "Medicine updated!" : "Medicine saved!",
                        Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private void loadForEdit(int id) {
        Executors.newSingleThreadExecutor().execute(() -> {
            editingMedicine = db.medicineDao().getMedicineById(id);
            runOnUiThread(() -> {
                if (editingMedicine == null) return;
                etName.setText(editingMedicine.getName());
                etDosage.setText(editingMedicine.getDosage());
                tvStartDate.setText(editingMedicine.getStartDate());
                tvEndDate.setText(editingMedicine.getEndDate());

                switch (editingMedicine.getType()) {
                    case "Syrup":
                        ((RadioButton) findViewById(R.id.rb_syrup)).setChecked(true);     break;
                    case "Injection":
                        ((RadioButton) findViewById(R.id.rb_injection)).setChecked(true); break;
                    default:
                        ((RadioButton) findViewById(R.id.rb_tablet)).setChecked(true);
                }

                if (editingMedicine.getReminderTimes() != null) {
                    for (String t : editingMedicine.getReminderTimes()) {
                        int h = Integer.parseInt(t.split(":")[0]);
                        if (h < 12) {
                            morningTime = t;
                            tvMorningTime.setText(format12h(t));
                            cbMorning.setChecked(true);
                        } else if (h < 18) {
                            afternoonTime = t;
                            tvAfternoonTime.setText(format12h(t));
                            cbAfternoon.setChecked(true);
                        } else {
                            nightTime = t;
                            tvNightTime.setText(format12h(t));
                            cbNight.setChecked(true);
                        }
                    }
                }
                btnSave.setText("Update Medicine");
                TextView tvTitle = findViewById(R.id.tv_title);
                if (tvTitle != null) tvTitle.setText("Edit Medicine");
            });
        });
    }

    private String formatDate(Calendar cal) {
        return String.format(Locale.getDefault(), "%04d-%02d-%02d",
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH));
    }

    private String fmt24(int h, int m) {
        return String.format(Locale.getDefault(), "%02d:%02d", h, m);
    }

    private String format12h(String t) {
        try {
            String[] p = t.split(":");
            int h = Integer.parseInt(p[0]);
            int m = Integer.parseInt(p[1]);
            String period = h < 12 ? "AM" : "PM";
            int d = (h == 0) ? 12 : (h <= 12) ? h : h - 12;
            return String.format(Locale.getDefault(), "%d:%02d %s", d, m, period);
        } catch (Exception e) { return t; }
    }
}
