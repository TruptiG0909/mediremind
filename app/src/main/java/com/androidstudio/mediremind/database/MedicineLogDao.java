package com.androidstudio.mediremind.database;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.androidstudio.mediremind.models.MedicineLog;
import java.util.List;

@Dao
public interface MedicineLogDao {

    @Insert
    long insert(MedicineLog log);

    @Update
    void update(MedicineLog log);

    @Query("SELECT * FROM medicine_logs ORDER BY timestamp DESC")
    LiveData<List<MedicineLog>> getAllLogs();

    @Query("SELECT * FROM medicine_logs WHERE scheduledDate = :date ORDER BY scheduledTime ASC")
    LiveData<List<MedicineLog>> getLogsByDate(String date);

    @Query("SELECT * FROM medicine_logs WHERE scheduledDate = :date ORDER BY scheduledTime ASC")
    List<MedicineLog> getLogsByDateSync(String date);

    @Query("SELECT * FROM medicine_logs WHERE medicineId = :medicineId ORDER BY timestamp DESC")
    LiveData<List<MedicineLog>> getLogsForMedicine(int medicineId);

    @Query("SELECT COUNT(*) FROM medicine_logs WHERE scheduledDate = :date AND status = 'taken'")
    int getTakenCountForDate(String date);

    @Query("SELECT COUNT(*) FROM medicine_logs WHERE scheduledDate = :date AND status = 'missed'")
    int getMissedCountForDate(String date);

    @Query("SELECT COUNT(*) FROM medicine_logs WHERE scheduledDate = :date AND status = 'pending'")
    int getPendingCountForDate(String date);

    @Query("SELECT COUNT(*) FROM medicine_logs WHERE scheduledDate = :date")
    int getTotalCountForDate(String date);

    @Query("UPDATE medicine_logs SET status = :status WHERE medicineId = :medicineId AND scheduledDate = :date AND scheduledTime = :time")
    void updateStatus(int medicineId, String date, String time, String status);

    @Query("SELECT * FROM medicine_logs WHERE scheduledDate BETWEEN :startDate AND :endDate ORDER BY scheduledDate DESC, scheduledTime ASC")
    LiveData<List<MedicineLog>> getLogsForRange(String startDate, String endDate);

    @Query("DELETE FROM medicine_logs")
    void clearAll();
}