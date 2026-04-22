package com.androidstudio.mediremind.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class PrefsManager {

    private static final String PREFS_NAME      = "mediremind_prefs";
    private static final String KEY_SOUND       = "sound_enabled";
    private static final String KEY_VIBRATION   = "vibration_enabled";
    private static final String KEY_SNOOZE_MIN  = "snooze_minutes";
    private static final String KEY_SUMMARY     = "daily_summary";
    private static final String KEY_NOTIF       = "notifications_enabled";

    private final SharedPreferences prefs;

    public PrefsManager(Context ctx) {
        prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    // All default to true so the app works without any settings visit
    public boolean isSoundEnabled()     { return prefs.getBoolean(KEY_SOUND,      true); }
    public boolean isVibrationEnabled() { return prefs.getBoolean(KEY_VIBRATION,  true); }
    public int     getSnoozeMinutes()   { return prefs.getInt(KEY_SNOOZE_MIN,        5); }
    public boolean isDailySummaryOn()   { return prefs.getBoolean(KEY_SUMMARY,    true); }
    public boolean isNotificationsOn()  { return prefs.getBoolean(KEY_NOTIF,      true); }

    public void setSoundEnabled(boolean v)     { prefs.edit().putBoolean(KEY_SOUND,     v).apply(); }
    public void setVibrationEnabled(boolean v) { prefs.edit().putBoolean(KEY_VIBRATION, v).apply(); }
    public void setSnoozeMinutes(int v)        { prefs.edit().putInt(KEY_SNOOZE_MIN,    v).apply(); }
    public void setDailySummaryOn(boolean v)   { prefs.edit().putBoolean(KEY_SUMMARY,   v).apply(); }
    public void setNotificationsOn(boolean v)  { prefs.edit().putBoolean(KEY_NOTIF,     v).apply(); }
}
