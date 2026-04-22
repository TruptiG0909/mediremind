package com.androidstudio.mediremind.models;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "medicine_logs")
public class MedicineLog {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private int medicineId;
    private String medicineName;
    private String dosage;
    private String scheduledTime;   // "HH:mm"
    private String scheduledDate;   // "yyyy-MM-dd"
    private String status;          // "taken", "missed", "pending"
    private long timestamp;

    public MedicineLog() {
        this.timestamp = System.currentTimeMillis();
        this.status = "pending";
    }

    // ── Getters ──────────────────────────────────────────
    public int getId() { return id; }
    public int getMedicineId() { return medicineId; }
    public String getMedicineName() { return medicineName; }
    public String getDosage() { return dosage; }
    public String getScheduledTime() { return scheduledTime; }
    public String getScheduledDate() { return scheduledDate; }
    public String getStatus() { return status; }
    public long getTimestamp() { return timestamp; }

    // ── Setters ──────────────────────────────────────────
    public void setId(int id) { this.id = id; }
    public void setMedicineId(int medicineId) { this.medicineId = medicineId; }
    public void setMedicineName(String medicineName) { this.medicineName = medicineName; }
    public void setDosage(String dosage) { this.dosage = dosage; }
    public void setScheduledTime(String scheduledTime) { this.scheduledTime = scheduledTime; }
    public void setScheduledDate(String scheduledDate) { this.scheduledDate = scheduledDate; }
    public void setStatus(String status) { this.status = status; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}