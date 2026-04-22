package com.androidstudio.mediremind.database;

import android.content.Context;
import androidx.room.*;
import androidx.room.TypeConverters;
import com.androidstudio.mediremind.models.Medicine;
import com.androidstudio.mediremind.models.MedicineLog;

@Database(entities = {Medicine.class, MedicineLog.class}, version = 1, exportSchema = false)
@TypeConverters(Converters.class)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;

    public abstract MedicineDao medicineDao();
    public abstract MedicineLogDao medicineLogDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "mediremind_db"
                    ).fallbackToDestructiveMigration().build();
                }
            }
        }
        return INSTANCE;
    }
}