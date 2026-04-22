package com.androidstudio.mediremind.activities;

import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.androidstudio.mediremind.R;
import com.androidstudio.mediremind.adapters.LogAdapter;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.utils.DateUtils;
import java.util.concurrent.Executors;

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
        String today = DateUtils.today();

        // Stats from DB
        Executors.newSingleThreadExecutor().execute(() -> {
            int taken   = db.medicineLogDao().getTakenCountForDate(today);
            int missed  = db.medicineLogDao().getMissedCountForDate(today);
            int pending = db.medicineLogDao().getPendingCountForDate(today);
            int total   = db.medicineLogDao().getTotalCountForDate(today);
            int rate    = total > 0 ? (int) ((taken / (float) total) * 100) : 0;

            runOnUiThread(() -> {
                tvTaken.setText(String.valueOf(taken));
                tvMissed.setText(String.valueOf(missed));
                tvPending.setText(String.valueOf(pending));
                tvTotal.setText(String.valueOf(total));
                tvRate.setText(rate + "%");
                progressAdherence.setProgress(rate);
            });
        });

        // Logs for today
        db.medicineLogDao().getLogsByDate(today)
                .observe(this, logs -> logAdapter.setLogs(logs));
    }
}