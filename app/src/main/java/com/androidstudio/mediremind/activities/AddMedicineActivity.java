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
import com.androidstudio.mediremind.database.MedicineLogDao;
import com.androidstudio.mediremind.utils.AlarmHelper;
import com.androidstudio.mediremind.utils.AppExecutors;
import com.androidstudio.mediremind.utils.DateUtils;
import java.util.*;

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
        if (editingId != -1) {
            // Block saving until the record is loaded; saving earlier created a duplicate.
            btnSave.setEnabled(false);
            loadForEdit(editingId);
        }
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
        tvStartDate.setText(DateUtils.formatStorageDate(cal));
        cal.add(Calendar.DAY_OF_YEAR, 7);
        tvEndDate.setText(DateUtils.formatStorageDate(cal));

        tvMorningTime.setText(DateUtils.formatTime12h(morningTime));
        tvAfternoonTime.setText(DateUtils.formatTime12h(afternoonTime));
        tvNightTime.setText(DateUtils.formatTime12h(nightTime));
    }

    private void setupDatePickers() {
        tvStartDate.setOnClickListener(v -> showDatePicker(tvStartDate));
        tvEndDate.setOnClickListener(v   -> showDatePicker(tvEndDate));
    }

    private void showDatePicker(TextView target) {
        // Open the picker on the field's current date instead of always "today".
        Calendar c = DateUtils.parseDate(target.getText().toString());
        if (c == null) c = Calendar.getInstance();
        new DatePickerDialog(this, (view, y, m, d) -> {
            Calendar p = Calendar.getInstance();
            p.set(y, m, d);
            target.setText(DateUtils.formatStorageDate(p));
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH),
                c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void setupTimePickers() {
        tvMorningTime.setOnClickListener(v -> pickTime(morningTime, (h, m) -> {
            morningTime = DateUtils.formatStorageTime(h, m);
            tvMorningTime.setText(DateUtils.formatTime12h(morningTime));
            cbMorning.setChecked(true);
        }));
        tvAfternoonTime.setOnClickListener(v -> pickTime(afternoonTime, (h, m) -> {
            afternoonTime = DateUtils.formatStorageTime(h, m);
            tvAfternoonTime.setText(DateUtils.formatTime12h(afternoonTime));
            cbAfternoon.setChecked(true);
        }));
        tvNightTime.setOnClickListener(v -> pickTime(nightTime, (h, m) -> {
            nightTime = DateUtils.formatStorageTime(h, m);
            tvNightTime.setText(DateUtils.formatTime12h(nightTime));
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

        // TreeSet: sorted and de-duplicated (two slots set to the same time
        // used to create duplicate alarms and log rows).
        Set<String> timeSet = new TreeSet<>();
        if (cbMorning.isChecked())   timeSet.add(morningTime);
        if (cbAfternoon.isChecked()) timeSet.add(afternoonTime);
        if (cbNight.isChecked())     timeSet.add(nightTime);
        List<String> times = new ArrayList<>(timeSet);

        if (times.isEmpty()) {
            Toast.makeText(this,
                    "Please select at least one reminder time",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String startDate = tvStartDate.getText().toString();
        String endDate   = tvEndDate.getText().toString();
        if (endDate.compareTo(startDate) < 0) {
            Toast.makeText(this, "End date cannot be before start date",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        final boolean isEdit = editingMedicine != null;
        Medicine medicine = isEdit ? editingMedicine : new Medicine();
        medicine.setName(name);
        medicine.setDosage(dosage);
        medicine.setType(type);
        medicine.setStartDate(startDate);
        medicine.setEndDate(endDate);
        medicine.setReminderTimes(times);
        if (!isEdit) {
            // Keep per-medicine sound/vibration choices when editing (they were reset to on).
            medicine.setSoundEnabled(true);
            medicine.setVibrationEnabled(true);
        }
        medicine.setActive(true);

        btnSave.setEnabled(false); // prevent double-tap duplicates

        AppExecutors.io().execute(() -> {
            int id;
            if (isEdit) {
                db.medicineDao().update(medicine);
                id = medicine.getId();
            } else {
                id = (int) db.medicineDao().insert(medicine);
                medicine.setId(id);
            }

            // Cancels every slot of this medicine (including ones removed in this edit)
            // and schedules the new times, honouring start/end dates.
            AlarmHelper.scheduleAlarms(getApplicationContext(), medicine);

            // ── Pending log entries for today, so stats are right before the first alarm ──
            MedicineLogDao logDao = db.medicineLogDao();
            String today = DateUtils.today();
            // Drop today's pending rows for slots that may have been removed/renamed.
            logDao.deletePendingForMedicineOnDate(id, today);
            if (DateUtils.isWithinRange(today, startDate, endDate)) {
                for (String t : times) {
                    if (logDao.findLog(id, today, t) != null) continue;
                    MedicineLog log = new MedicineLog();
                    log.setMedicineId(id);
                    log.setMedicineName(name);
                    log.setDosage(dosage);
                    log.setScheduledTime(t);
                    log.setScheduledDate(today);
                    log.setStatus("pending");
                    logDao.insert(log);
                }
            }

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(this,
                        isEdit ? "Medicine updated!" : "Medicine saved!",
                        Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private void loadForEdit(int id) {
        AppExecutors.io().execute(() -> {
            Medicine loaded = db.medicineDao().getMedicineById(id);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                btnSave.setEnabled(true);
                if (loaded == null) {
                    Toast.makeText(this, "Medicine not found", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                editingMedicine = loaded;
                etName.setText(editingMedicine.getName());
                etDosage.setText(editingMedicine.getDosage());
                tvStartDate.setText(editingMedicine.getStartDate());
                tvEndDate.setText(editingMedicine.getEndDate());

                String type = editingMedicine.getType() != null ? editingMedicine.getType() : "";
                switch (type) {
                    case "Syrup":
                        ((RadioButton) findViewById(R.id.rb_syrup)).setChecked(true);     break;
                    case "Injection":
                        ((RadioButton) findViewById(R.id.rb_injection)).setChecked(true); break;
                    default:
                        ((RadioButton) findViewById(R.id.rb_tablet)).setChecked(true);
                }

                if (editingMedicine.getReminderTimes() != null) {
                    for (String t : editingMedicine.getReminderTimes()) {
                        int h;
                        try { h = Integer.parseInt(t.split(":")[0].trim()); }
                        catch (Exception e) { continue; }
                        if (h < 12) {
                            morningTime = t;
                            tvMorningTime.setText(DateUtils.formatTime12h(t));
                            cbMorning.setChecked(true);
                        } else if (h < 18) {
                            afternoonTime = t;
                            tvAfternoonTime.setText(DateUtils.formatTime12h(t));
                            cbAfternoon.setChecked(true);
                        } else {
                            nightTime = t;
                            tvNightTime.setText(DateUtils.formatTime12h(t));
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

}
