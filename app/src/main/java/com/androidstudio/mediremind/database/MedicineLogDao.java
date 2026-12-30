package com.androidstudio.mediremind.database;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.androidstudio.mediremind.models.MedicineLog;
import java.util.List;

@Dao
public interface MedicineLogDao {

    /** medicineId used for the synthetic "Daily Summary" history rows. */
    int SUMMARY_MEDICINE_ID = -1;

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

    @Query("SELECT * FROM medicine_logs WHERE medicineId = :medicineId AND scheduledDate = :date AND scheduledTime = :time LIMIT 1")
    MedicineLog findLog(int medicineId, String date, String time);

    // Counts exclude the synthetic daily-summary rows (medicineId = -1),
    // which previously inflated Total/Taken/Pending after 21:00.
    @Query("SELECT COUNT(*) FROM medicine_logs WHERE scheduledDate = :date AND status = 'taken' AND medicineId != -1")
    int getTakenCountForDate(String date);

    @Query("SELECT COUNT(*) FROM medicine_logs WHERE scheduledDate = :date AND status = 'missed' AND medicineId != -1")
    int getMissedCountForDate(String date);

    @Query("SELECT COUNT(*) FROM medicine_logs WHERE scheduledDate = :date AND status = 'pending' AND medicineId != -1")
    int getPendingCountForDate(String date);

    @Query("SELECT COUNT(*) FROM medicine_logs WHERE scheduledDate = :date AND medicineId != -1")
    int getTotalCountForDate(String date);

    /** @return number of rows updated (0 if no log exists yet). */
    @Query("UPDATE medicine_logs SET status = :status WHERE medicineId = :medicineId AND scheduledDate = :date AND scheduledTime = :time")
    int updateStatus(int medicineId, String date, String time, String status);

    /** Doses still pending from earlier days were never taken: mark them missed. */
    @Query("UPDATE medicine_logs SET status = 'missed' WHERE status = 'pending' AND scheduledDate < :date AND medicineId != -1")
    int markPendingAsMissedBefore(String date);

    @Query("DELETE FROM medicine_logs WHERE medicineId = -1 AND scheduledDate = :date")
    void deleteSummaryForDate(String date);

    @Query("DELETE FROM medicine_logs WHERE medicineId = :medicineId AND scheduledDate = :date AND status = 'pending'")
    void deletePendingForMedicineOnDate(int medicineId, String date);

    @Query("SELECT * FROM medicine_logs WHERE scheduledDate BETWEEN :startDate AND :endDate ORDER BY scheduledDate DESC, scheduledTime ASC")
    LiveData<List<MedicineLog>> getLogsForRange(String startDate, String endDate);

    @Query("DELETE FROM medicine_logs")
    void clearAll();
}
