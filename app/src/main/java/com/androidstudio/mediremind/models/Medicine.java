package com.androidstudio.mediremind.models;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;
import com.androidstudio.mediremind.database.Converters;
import java.util.List;

@Entity(tableName = "medicines")
@TypeConverters(Converters.class)
public class Medicine {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private String name;
    private String dosage;
    private String type; // tablet, syrup, injection
    private String startDate;
    private String endDate;
    private List<String> reminderTimes; // e.g. ["08:00","14:00","21:00"]
    private boolean soundEnabled;
    private boolean vibrationEnabled;
    private boolean active;
    private long createdAt;

    public Medicine() {
        this.soundEnabled = true;
        this.vibrationEnabled = true;
        this.active = true;
        this.createdAt = System.currentTimeMillis();
    }

    // ── Getters ──────────────────────────────────────────
    public int getId() { return id; }
    public String getName() { return name; }
    public String getDosage() { return dosage; }
    public String getType() { return type; }
    public String getStartDate() { return startDate; }
    public String getEndDate() { return endDate; }
    public List<String> getReminderTimes() { return reminderTimes; }
    public boolean isSoundEnabled() { return soundEnabled; }
    public boolean isVibrationEnabled() { return vibrationEnabled; }
    public boolean isActive() { return active; }
    public long getCreatedAt() { return createdAt; }

    // ── Setters ──────────────────────────────────────────
    public void setId(int id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setDosage(String dosage) { this.dosage = dosage; }
    public void setType(String type) { this.type = type; }
    public void setStartDate(String startDate) { this.startDate = startDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }
    public void setReminderTimes(List<String> reminderTimes) { this.reminderTimes = reminderTimes; }
    public void setSoundEnabled(boolean soundEnabled) { this.soundEnabled = soundEnabled; }
    public void setVibrationEnabled(boolean vibrationEnabled) { this.vibrationEnabled = vibrationEnabled; }
    public void setActive(boolean active) { this.active = active; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public String getTypeEmoji() {
        switch (type != null ? type.toLowerCase(java.util.Locale.ROOT) : "") {
            case "syrup":     return "🧴";
            case "injection": return "💉";
            default:          return "💊";
        }
    }
}