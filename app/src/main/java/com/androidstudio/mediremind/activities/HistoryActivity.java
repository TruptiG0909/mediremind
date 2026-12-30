package com.androidstudio.mediremind.activities;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.tabs.TabLayout;
import com.androidstudio.mediremind.R;
import com.androidstudio.mediremind.adapters.LogAdapter;
import androidx.lifecycle.LiveData;
import com.androidstudio.mediremind.database.AppDatabase;
import com.androidstudio.mediremind.models.MedicineLog;
import java.util.List;
import com.androidstudio.mediremind.utils.DateUtils;

public class HistoryActivity extends AppCompatActivity {

    private LogAdapter  adapter;
    private AppDatabase db;
    private TextView    tvRangeLabel;
    private LiveData<List<MedicineLog>> currentLogs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        db = AppDatabase.getInstance(this);

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        RecyclerView rv = findViewById(R.id.rv_logs);
        adapter = new LogAdapter();
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        tvRangeLabel = findViewById(R.id.tv_range_label);

        TabLayout tabLayout = findViewById(R.id.tab_layout);
        // 5 tabs only: Today / Week / Month / Year / All Time
        tabLayout.addTab(tabLayout.newTab().setText("Today"));
        tabLayout.addTab(tabLayout.newTab().setText("Week"));
        tabLayout.addTab(tabLayout.newTab().setText("Month"));
        tabLayout.addTab(tabLayout.newTab().setText("Year"));
        tabLayout.addTab(tabLayout.newTab().setText("All Time"));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                loadLogs(tab.getPosition());
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        loadLogs(0); // default: Today
    }

    private void loadLogs(int tabIndex) {
        String today = DateUtils.today();
        String start, end, label;

        switch (tabIndex) {
            case 1:
                start = DateUtils.getDateNDaysAgo(6);
                end   = today;
                label = "Last 7 days";
                break;
            case 2:
                start = DateUtils.getDateNDaysAgo(29);
                end   = today;
                label = "Last 30 days";
                break;
            case 3:
                start = DateUtils.getDateNDaysAgo(364);
                end   = today;
                label = "Last 1 year";
                break;
            case 4:
                start = "2000-01-01";
                end   = today;
                label = "All time";
                break;
            default: // 0 = Today
                start = today;
                end   = today;
                label = "Today  ·  " + DateUtils.formatDisplay(today);
        }

        tvRangeLabel.setText(label);
        // Detach the previous tab's query; otherwise every tab switch added another
        // observer and an older range could overwrite the list on the next DB change.
        if (currentLogs != null) currentLogs.removeObservers(this);
        currentLogs = db.medicineLogDao().getLogsForRange(start, end);
        currentLogs.observe(this, logs -> adapter.setLogs(logs));
    }
}
