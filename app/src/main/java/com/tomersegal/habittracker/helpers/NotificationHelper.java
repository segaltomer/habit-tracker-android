package com.tomersegal.habittracker.helpers;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import com.tomersegal.habittracker.models.Habit;
import com.tomersegal.habittracker.receivers.AlarmReceiver;

import java.util.Calendar;

/**
 * NotificationHelper - מחלקה לניהול התראות ותזמון תזכורות
 *
 * אחראית על:
 *   1. יצירת Notification Channel (חובה ב-Android 8+)
 *   2. תזמון תזכורת יומית לכל הרגל דרך AlarmManager
 *   3. ביטול תזמון
 *
 * שימוש:
 *   NotificationHelper helper = new NotificationHelper(context);
 *   helper.scheduleHabitReminder(habit);
 *   helper.cancelHabitReminder(habit);
 */
public class NotificationHelper {

    private static final String TAG = "NotificationHelper";

    // מזהה הערוץ - חובה ב-Android 8.0 (API 26) ומעלה
    public static final String CHANNEL_ID = "habit_reminders_channel";
    public static final String CHANNEL_NAME = "תזכורות הרגלים";
    public static final String CHANNEL_DESC = "תזכורות יומיות לביצוע ההרגלים שלך";

    // מפתחות לשליחת נתונים ל-AlarmReceiver
    public static final String EXTRA_HABIT_ID   = "habit_id";
    public static final String EXTRA_HABIT_NAME = "habit_name";

    private final Context context;
    private final AlarmManager alarmManager;
    private final NotificationManager notificationManager;

    /**
     * Constructor
     * @param context הקונטקסט של האפליקציה
     */
    public NotificationHelper(Context context) {
        this.context = context.getApplicationContext();
        this.alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        this.notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        createNotificationChannel();
    }

    // ======== ניהול ערוץ התראות ========

    /**
     * יצירת Notification Channel
     * חובה ב-Android 8.0 (API 26) ומעלה, מתעלם בגרסאות ישנות יותר
     */
    public void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(CHANNEL_DESC);
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{0, 300, 200, 300});

            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
                Log.d(TAG, "Notification channel created: " + CHANNEL_ID);
            }
        }
    }

    // ======== תזמון תזכורות ========

    /**
     * תזמון תזכורת יומית חוזרת לפי שעת ההרגל
     *
     * הלוגיקה:
     *   1. מפרסרים את שעת ההרגל (פורמט "HH:mm")
     *   2. בונים Calendar לשעה הזו היום
     *   3. אם השעה כבר עברה היום - מזמנים למחר
     *   4. מגדירים AlarmManager עם setRepeating (כל 24 שעות)
     *
     * @param habit ההרגל שיש לתזמן לו תזכורת
     */
    public void scheduleHabitReminder(Habit habit) {
        if (habit == null || habit.getId() == null) {
            Log.w(TAG, "Cannot schedule reminder: habit or ID is null");
            return;
        }

        if (habit.getReminderTime() == null || habit.getReminderTime().isEmpty()) {
            Log.d(TAG, "No reminder time set for habit: " + habit.getName());
            return;
        }

        try {
            // פרסור שעת התזכורת "HH:mm"
            String[] timeParts = habit.getReminderTime().split(":");
            int hour   = Integer.parseInt(timeParts[0]);
            int minute = Integer.parseInt(timeParts[1]);

            // בניית Calendar לשעה הנכונה
            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.HOUR_OF_DAY, hour);
            calendar.set(Calendar.MINUTE, minute);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);

            // אם השעה כבר עברה היום - מזמנים למחר
            if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
                calendar.add(Calendar.DAY_OF_YEAR, 1);
                Log.d(TAG, "Time already passed today, scheduling for tomorrow");
            }

            // בניית ה-PendingIntent שיופעל כשהאזעקה תצלצל
            PendingIntent pendingIntent = buildPendingIntent(habit);

            // הגדרת האזעקה החוזרת - כל 24 שעות
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                try {
                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            calendar.getTimeInMillis(),
                            pendingIntent
                    );
                } catch (SecurityException e) {
                    Log.e(TAG, "No permission to schedule exact alarm", e);
                    // fallback - לא מדויק אבל עדיין יעבוד
                    alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            calendar.getTimeInMillis(),
                            pendingIntent
                    );
                }
            }
            else {
                alarmManager.setRepeating(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        AlarmManager.INTERVAL_DAY,
                        pendingIntent
                );
            }

            Log.d(TAG, String.format("Reminder scheduled for habit '%s' at %02d:%02d",
                    habit.getName(), hour, minute));

        } catch (Exception e) {
            Log.e(TAG, "Error scheduling reminder for: " + habit.getName(), e);
        }
    }

    /**
     * ביטול תזכורת לפי הרגל
     * חשוב לקרוא לפעולה זו לפני מחיקת הרגל או שינוי שעת התזכורת
     *
     * @param habit ההרגל שיש לבטל את תזכורתו
     */
    public void cancelHabitReminder(Habit habit) {
        if (habit == null || habit.getId() == null) {
            Log.w(TAG, "Cannot cancel reminder: habit or ID is null");
            return;
        }

        PendingIntent pendingIntent = buildPendingIntent(habit);
        alarmManager.cancel(pendingIntent);
        pendingIntent.cancel();

        Log.d(TAG, "Reminder cancelled for habit: " + habit.getName());
    }

    /**
     * תזמון מחדש לכל ההרגלים - משמש אחרי הפעלה מחדש של המכשיר
     * נקרא מ-AlarmReceiver כאשר מגיע BOOT_COMPLETED
     *
     * @param habits רשימת כל ההרגלים לתזמון
     */
    public void rescheduleAllReminders(java.util.List<Habit> habits) {
        if (habits == null || habits.isEmpty()) {
            Log.d(TAG, "No habits to reschedule");
            return;
        }

        for (Habit habit : habits) {
            scheduleHabitReminder(habit);
        }

        Log.d(TAG, "Rescheduled reminders for " + habits.size() + " habits");
    }

    // ======== פעולות עזר פרטיות ========

    /**
     * בניית PendingIntent עבור AlarmManager
     * משתמש ב-requestCode ייחודי לכל הרגל (hashCode של ה-ID)
     * כדי שניתן יהיה לבטל/לעדכן כל תזכורת בנפרד
     *
     * @param habit ההרגל
     * @return PendingIntent מוכן
     */
    private PendingIntent buildPendingIntent(Habit habit) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra(EXTRA_HABIT_ID,   habit.getId());
        intent.putExtra(EXTRA_HABIT_NAME, habit.getName());

        // requestCode ייחודי - hashCode של ה-ID מבטיח שלכל הרגל יש PendingIntent נפרד
        int requestCode = Math.abs(habit.getId().hashCode());

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        return PendingIntent.getBroadcast(context, requestCode, intent, flags);
    }
}