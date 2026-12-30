package com.androidstudio.mediremind.database;

import static org.junit.Assert.*;

import android.content.Context;
import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.androidstudio.mediremind.models.MedicineLog;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class MedicineLogDaoTest {

    private AppDatabase db;
    private MedicineLogDao dao;

    @Before
    public void setUp() {
        Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase.class).allowMainThreadQueries().build();
        dao = db.medicineLogDao();
    }

    @After
    public void tearDown() { db.close(); }

    private void log(int medId, String date, String time, String status) {
        MedicineLog l = new MedicineLog();
        l.setMedicineId(medId);
        l.setMedicineName("M" + medId);
        l.setDosage("1");
        l.setScheduledDate(date);
        l.setScheduledTime(time);
        l.setStatus(status);
        dao.insert(l);
    }

    @Test
    public void counts_excludeSummaryRows() {
        log(1, "2026-12-30", "08:00", "taken");
        log(1, "2026-12-30", "21:00", "pending");
        log(MedicineLogDao.SUMMARY_MEDICINE_ID, "2026-12-30", "21:00", "taken");
        assertEquals(2, dao.getTotalCountForDate("2026-12-30"));
        assertEquals(1, dao.getTakenCountForDate("2026-12-30"));
        assertEquals(1, dao.getPendingCountForDate("2026-12-30"));
    }

    @Test
    public void markMissed_onlyAffectsEarlierDaysAndRealDoses() {
        log(1, "2026-12-29", "08:00", "pending");
        log(1, "2026-12-29", "21:00", "taken");
        log(MedicineLogDao.SUMMARY_MEDICINE_ID, "2026-12-29", "21:00", "pending");
        log(1, "2026-12-30", "08:00", "pending");
        assertEquals(1, dao.markPendingAsMissedBefore("2026-12-30"));
        assertEquals(1, dao.getMissedCountForDate("2026-12-29"));
        assertEquals(1, dao.getPendingCountForDate("2026-12-30"));
        assertEquals("pending", dao.findLog(-1, "2026-12-29", "21:00").getStatus());
    }

    @Test
    public void updateStatus_reportsRowsAndSummaryReplaced() {
        assertEquals(0, dao.updateStatus(1, "2026-12-30", "08:00", "taken"));
        log(1, "2026-12-30", "08:00", "pending");
        assertEquals(1, dao.updateStatus(1, "2026-12-30", "08:00", "taken"));

        log(MedicineLogDao.SUMMARY_MEDICINE_ID, "2026-12-30", "21:00", "pending");
        dao.deleteSummaryForDate("2026-12-30");
        assertNull(dao.findLog(-1, "2026-12-30", "21:00"));
        assertNotNull(dao.findLog(1, "2026-12-30", "08:00"));
    }
}
