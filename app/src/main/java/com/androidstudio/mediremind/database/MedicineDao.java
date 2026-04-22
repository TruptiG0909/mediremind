package com.androidstudio.mediremind.database;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.androidstudio.mediremind.models.Medicine;
import java.util.List;

@Dao
public interface MedicineDao {

    @Insert
    long insert(Medicine medicine);

    @Update
    void update(Medicine medicine);

    @Delete
    void delete(Medicine medicine);

    @Query("SELECT * FROM medicines ORDER BY createdAt DESC")
    LiveData<List<Medicine>> getAllMedicines();

    @Query("SELECT * FROM medicines ORDER BY createdAt DESC")
    List<Medicine> getAllMedicinesSync();

    @Query("SELECT * FROM medicines WHERE id = :id")
    Medicine getMedicineById(int id);

    @Query("SELECT * FROM medicines WHERE active = 1 ORDER BY createdAt DESC")
    List<Medicine> getActiveMedicines();

    @Query("UPDATE medicines SET active = 0 WHERE id = :id")
    void deactivateMedicine(int id);

    @Query("SELECT COUNT(*) FROM medicines WHERE active = 1")
    int getActiveMedicineCount();
}