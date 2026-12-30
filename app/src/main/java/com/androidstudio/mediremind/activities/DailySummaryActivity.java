package com.androidstudio.mediremind.activities;

import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.androidstudio.mediremind.R;
import com.androidstudio.mediremind.adapters.LogAdapter;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.database.MedicineLogDao;
import com.androidstudio.mediremind.models.MedicineLog;
import com.androidstudio.mediremind.utils.DateUtils;
import java.util.List;

public class DailySummaryActivity extends AppCompatActivity {

    private AppDatabase db;
    private TextView tvDate, tvTaken, tvMissed, tvPending, tvTotal, tvRate;
    private ProgressBar progressAdherence;
    private LogAdapter logAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_daily_summary);

        db = AppDatabase.getInstance(this);

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        bindViews();
        setupRecyclerView();
        loadSummary();
    }

    private void bindViews() {
        tvDate        = findViewById(R.id.tv_summary_date);
        tvTaken       = findViewById(R.id.tv_taken_count);
        tvMissed      = findViewById(R.id.tv_missed_count);
        tvPending     = findViewById(R.id.tv_pending_count);
        tvTotal       = findViewById(R.id.tv_total_count);
        tvRate        = findViewById(R.id.tv_adherence_rate);
        progressAdherence = findViewById(R.id.progress_adherence);
        tvDate.setText(DateUtils.getDayName(DateUtils.today()) + ", " +
                DateUtils.formatDisplay(DateUtils.today()));
    }

    private void setupRecyclerView() {
        RecyclerView rv = findViewById(R.id.rv_summary_logs);
        logAdapter = new LogAdapter();
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(logAdapter);
    }

    private void loadSummary() {
        // One LiveData drives both the list and the stats, so they stay in sync
        // (stats used to be a one-off query that never refreshed).
        db.medicineLogDao().getLogsByDate(DateUtils.today()).observe(this, logs -> {
            logAdapter.setLogs(logs);
            renderStats(logs);
        });
    }

    private void renderStats(List<MedicineLog> logs) {
        int taken = 0, missed = 0, pending = 0;
        if (logs != null) {
            for (MedicineLog log : logs) {
                if (log.getMedicineId() == MedicineLogDao.SUMMARY_MEDICINE_ID) continue;
                if ("taken".equals(log.getStatus()))       taken++;
                else if ("missed".equals(log.getStatus())) missed++;
                else                                        pending++;
            }
        }
        int total = taken + missed + pending;
        int rate  = total > 0 ? Math.round(taken * 100f / total) : 0;

        tvTaken.setText(String.valueOf(taken));
        tvMissed.setText(String.valueOf(missed));
        tvPending.setText(String.valueOf(pending));
        tvTotal.setText(String.valueOf(total));
        tvRate.setText(rate + "%");
        progressAdherence.setProgress(rate);
    }
}
