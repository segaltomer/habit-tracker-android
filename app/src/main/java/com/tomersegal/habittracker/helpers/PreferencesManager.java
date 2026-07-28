package com.tomersegal.habittracker.helpers;

import android.content.Context;
import android.content.SharedPreferences;

public class PreferencesManager {

    private static final String PREFS_NAME        = "habit_tracker_prefs";
    private static final String KEY_NOTIFICATIONS  = "notifications_enabled";
    private static final String KEY_DEFAULT_TIME   = "default_reminder_time";
    private static final String KEY_DARK_MODE      = "dark_mode_enabled";

    private final SharedPreferences prefs;

    public PreferencesManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isNotificationsEnabled() {
        return prefs.getBoolean(KEY_NOTIFICATIONS, true);
    }

    public void setNotificationsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS, enabled).apply();
    }

    public String getDefaultReminderTime() {
        return prefs.getString(KEY_DEFAULT_TIME, "");
    }

    public void setDefaultReminderTime(String time) {
        prefs.edit().putString(KEY_DEFAULT_TIME, time).apply();
    }

    public boolean isDarkModeEnabled() {
        return prefs.getBoolean(KEY_DARK_MODE, false);
    }

    public void setDarkModeEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply();
    }
}