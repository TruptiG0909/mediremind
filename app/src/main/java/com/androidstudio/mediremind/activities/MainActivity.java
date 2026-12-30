package com.androidstudio.mediremind.activities;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.androidstudio.mediremind.R;
import com.androidstudio.mediremind.adapters.MedicineAdapter;
import com.androidstudio.mediremind.database.AppDatabase;
import androidx.lifecycle.LiveData;
import com.androidstudio.mediremind.database.MedicineLogDao;
import com.androidstudio.mediremind.models.Medicine;
import com.androidstudio.mediremind.models.MedicineLog;
import com.androidstudio.mediremind.utils.AlarmHelper;
import com.androidstudio.mediremind.utils.AppExecutors;
import com.androidstudio.mediremind.utils.DateUtils;
import java.util.List;

public class MainActivity extends AppCompatActivity
        implements MedicineAdapter.OnMedicineClickListener {

    private MedicineAdapter adapter;
    private AppDatabase db;
    private TextView tvGreeting, tvDate, tvTotal, tvTaken, tvPending;

    // Today's logs, observed so stats update live (e.g. after tapping "Taken"
    // on a notification while the app is open). Re-bound when the date changes.
    private LiveData<List<MedicineLog>> todayLogs;
    private String observedDate;

    private final ActivityResultLauncher<String> notifPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        if (!granted)
                            Toast.makeText(this,
                                    "Enable notifications to receive medicine reminders",
                                    Toast.LENGTH_LONG).show();
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = AppDatabase.getInstance(this);

        bindViews();
        setupRecyclerView();
        setupBottomNav();
        setupFab();
        requestNotificationPermission();
        updateGreeting();

        // Observe LiveData once — auto-refreshes when DB changes
        loadMedicines();
    }

    @Override
    protected void onResume() {
        super.onResume();
        observeTodayStats();
        updateGreeting();
    }

    private void bindViews() {
        tvGreeting = findViewById(R.id.tv_greeting);
        tvDate     = findViewById(R.id.tv_date);
        tvTotal    = findViewById(R.id.tv_total);
        tvTaken    = findViewById(R.id.tv_taken);
        tvPending  = findViewById(R.id.tv_pending);
    }

    private void setupRecyclerView() {
        RecyclerView rv = findViewById(R.id.rv_medicines);
        adapter = new MedicineAdapter(this);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);
    }

    private void loadMedicines() {
        db.medicineDao().getAllMedicines().observe(this, medicines -> {
            adapter.setMedicines(medicines);
            View empty = findViewById(R.id.layout_empty);
            if (empty != null) {
                empty.setVisibility(
                        (medicines == null || medicines.isEmpty())
                                ? View.VISIBLE : View.GONE);
            }
        });
    }

    private void observeTodayStats() {
        String today = DateUtils.today();
        if (today.equals(observedDate)) return;
        if (todayLogs != null) todayLogs.removeObservers(this);
        observedDate = today;
        todayLogs = db.medicineLogDao().getLogsByDate(today);
        todayLogs.observe(this, this::renderStats);
    }

    private void renderStats(List<MedicineLog> logs) {
        int total = 0, taken = 0, pending = 0;
        if (logs != null) {
            for (MedicineLog log : logs) {
                if (log.getMedicineId() == MedicineLogDao.SUMMARY_MEDICINE_ID) continue;
                total++;
                if ("taken".equals(log.getStatus()))        taken++;
                else if ("pending".equals(log.getStatus())) pending++;
            }
        }
        tvTotal.setText(String.valueOf(total));
        tvTaken.setText(String.valueOf(taken));
        tvPending.setText(String.valueOf(pending));
    }

    private void updateGreeting() {
        int hour = java.util.Calendar.getInstance()
                .get(java.util.Calendar.HOUR_OF_DAY);
        String greeting;
        if (hour < 12)      greeting = "Good morning! 👋";
        else if (hour < 17) greeting = "Good afternoon! 👋";
        else                greeting = "Good evening! 👋";
        tvGreeting.setText(greeting);
        tvDate.setText(DateUtils.getDayName(DateUtils.today())
                + ", " + DateUtils.formatDisplay(DateUtils.today()));
    }

    private void setupBottomNav() {
        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setSelectedItemId(R.id.nav_home);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            // Other items open a new screen: return false so "Home" stays highlighted
            // when the user comes back (previously the wrong tab stayed selected).
            if (id == R.id.nav_home)     return true;
            if (id == R.id.nav_add)      startActivity(new Intent(this, AddMedicineActivity.class));
            else if (id == R.id.nav_history)  startActivity(new Intent(this, HistoryActivity.class));
            else if (id == R.id.nav_settings) startActivity(new Intent(this, SettingsActivity.class));
            return false;
        });
    }

    private void setupFab() {
        FloatingActionButton fab = findViewById(R.id.fab_add);
        fab.setOnClickListener(v ->
                startActivity(new Intent(this, AddMedicineActivity.class)));
    }

    @Override
    public void onClick(Medicine medicine) {
        Intent i = new Intent(this, AddMedicineActivity.class);
        i.putExtra("medicine_id", medicine.getId());
        startActivity(i);
    }

    @Override
    public void onEdit(Medicine medicine) {
        Intent i = new Intent(this, AddMedicineActivity.class);
        i.putExtra("medicine_id", medicine.getId());
        startActivity(i);
    }

    @Override
    public void onDelete(Medicine medicine) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Medicine")
                .setMessage("Remove \"" + medicine.getName() + "\" and all its reminders?")
                .setPositiveButton("Delete", (d, w) ->
                        AppExecutors.io().execute(() -> {
                            AlarmHelper.cancelAlarms(this, medicine);
                            db.medicineDao().delete(medicine);
                            runOnUiThread(() -> Toast.makeText(this,
                                    medicine.getName() + " deleted",
                                    Toast.LENGTH_SHORT).show());
                        }))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }
}
