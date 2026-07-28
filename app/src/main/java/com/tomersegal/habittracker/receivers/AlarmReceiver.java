package com.tomersegal.habittracker.receivers;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.tomersegal.habittracker.R;
import com.tomersegal.habittracker.activities.MainActivity;
import com.tomersegal.habittracker.helpers.FirebaseHelper;
import com.tomersegal.habittracker.helpers.NotificationHelper;
import com.tomersegal.habittracker.models.HabitManager;

import android.app.PendingIntent;
import android.os.Build;

/**
 * AlarmReceiver - מאזין לאירועי AlarmManager ו-BOOT_COMPLETED
 *
 * מחלקה זו מטפלת בשני מקרים:
 *   1. תזכורת יומית להרגל (ACTION מ-AlarmManager)
 *   2. אתחול מחדש של המכשיר - תזמון מחדש של כל התזכורות
 *
 * כיצד זה עובד:
 *   AlarmManager שולח Intent -> onReceive מתעורר ->
 *   בונה Notification -> NotificationManager מציג אותה
 *
 * הערה: BroadcastReceiver חייב לסיים עבודתו מהר!
 * לא לבצע פעולות ארוכות בתוכו - במידת הצורך להעביר ל-Service.
 */
public class AlarmReceiver extends BroadcastReceiver {

    private static final String TAG = "AlarmReceiver";

    // מזהה בסיס ל-Notification - נוסיף hashCode של ה-ID כדי שיהיה ייחודי
    private static final int NOTIFICATION_BASE_ID = 1000;

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        Log.d(TAG, "onReceive called with action: " + action);

        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            // המכשיר אותחל מחדש - צריך לתזמן מחדש את כל התזכורות
            handleBootCompleted(context);
        } else {
            // תזכורת רגילה לפי הרגל
            handleHabitReminder(context, intent);
        }
    }

    // ======== טיפול בתזכורת הרגל ========

    /**
     * מציג Notification לתזכורת הרגל
     * ומתזמן מחדש את האזעקה ל-24 שעות מאוחר יותר (לגרסאות Android M+)
     *
     * @param context הקונטקסט
     * @param intent ה-Intent שהגיע מ-AlarmManager עם פרטי ההרגל
     */
    private void handleHabitReminder(Context context, Intent intent) {
        String habitId   = intent.getStringExtra(NotificationHelper.EXTRA_HABIT_ID);
        String habitName = intent.getStringExtra(NotificationHelper.EXTRA_HABIT_NAME);

        if (habitId == null || habitName == null) {
            Log.w(TAG, "Missing habit data in intent");
            return;
        }

        Log.d(TAG, "Showing reminder for habit: " + habitName);

        // הצגת ה-Notification
        showNotification(context, habitId, habitName);

        // ב-Android M+ האזעקה אינה חוזרת אוטומטית - נתזמן מחדש ל-24 שעות
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            rescheduleFor24Hours(context, habitId, habitName);
        }
    }

    /**
     * בניה והצגת ה-Notification
     *
     * @param context  הקונטקסט
     * @param habitId  מזהה ההרגל
     * @param habitName שם ההרגל לתצוגה
     */
    /**
     * בניה והצגת ה-Notification עם הגדרות להקפצה (Heads-up)
     *
     * @param context  הקונטקסט
     * @param habitId  מזהה ההרגל
     * @param habitName שם ההרגל לתצוגה
     */
    private void showNotification(Context context, String habitId, String habitName) {
        // Intent שנפתח כשלוחצים על ה-Notification
        Intent mainIntent = new Intent(context, MainActivity.class);
        mainIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        mainIntent.putExtra(NotificationHelper.EXTRA_HABIT_ID, habitId);

        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            piFlags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                habitId.hashCode(),
                mainIntent,
                piFlags
        );

        // בניית ה-Notification
        NotificationCompat.Builder builder = new NotificationCompat.Builder(
                context, NotificationHelper.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("⏰ תזכורת: " + habitName)
                .setContentText("אל תשכח לבצע את ההרגל שלך היום!")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("הגיע הזמן לבצע את ההרגל: " + habitName + "\nאתה עושה עבודה מעולה - המשך כך! 💪"))

                // הגדרות עדיפות להקפצה על המסך
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)

                // שימוש בצליל ותאורה כברירת מחדל + רטט מותאם אישית (מונע התנגשות עם DEFAULT_ALL)
                .setDefaults(NotificationCompat.DEFAULT_SOUND | NotificationCompat.DEFAULT_LIGHTS)
                .setVibrate(new long[]{0, 300, 200, 300})

                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        // מזהה ייחודי לכל הרגל - מונע דריסת התראות
        int notificationId = NOTIFICATION_BASE_ID + habitId.hashCode();

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(notificationId, builder.build());
            Log.d(TAG, "Notification shown for: " + habitName + " (id=" + notificationId + ")");
        }
    }


    /**
     * תזמון מחדש ל-24 שעות - נדרש ב-Android M+ כי setExactAndAllowWhileIdle אינו חוזר
     *
     * @param context   הקונטקסט
     * @param habitId   מזהה ההרגל
     * @param habitName שם ההרגל
     */
    private void rescheduleFor24Hours(Context context, String habitId, String habitName) {
        android.app.AlarmManager alarmManager =
                (android.app.AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra(NotificationHelper.EXTRA_HABIT_ID,   habitId);
        intent.putExtra(NotificationHelper.EXTRA_HABIT_NAME, habitName);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, Math.abs(habitId.hashCode()), intent, flags);

        // 24 שעות מעכשיו
        long nextTrigger = System.currentTimeMillis() + 86_400_000L; // 24 שעות במילישניות

        try {
            alarmManager.setExactAndAllowWhileIdle(
                    android.app.AlarmManager.RTC_WAKEUP,
                    nextTrigger,
                    pendingIntent
            );
        } catch (SecurityException e) {
            Log.e(TAG, "No permission to reschedule exact alarm", e);
            alarmManager.setAndAllowWhileIdle(
                    android.app.AlarmManager.RTC_WAKEUP,
                    nextTrigger,
                    pendingIntent
            );
        }

        Log.d(TAG, "Rescheduled alarm for 24h later: " + habitName);
    }

    // ======== טיפול באתחול המכשיר ========

    /**
     * מתזמן מחדש את כל תזכורות ההרגלים אחרי BOOT_COMPLETED
     * טוען הרגלים מ-Firebase ומפעיל את NotificationHelper לכל אחד
     *
     * @param context הקונטקסט
     */
    private void handleBootCompleted(Context context) {
        Log.d(TAG, "Device booted - rescheduling all reminders");

        FirebaseHelper firebaseHelper = new FirebaseHelper();
        NotificationHelper notificationHelper = new NotificationHelper(context);

        firebaseHelper.loadAllHabits(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                notificationHelper.rescheduleAllReminders(task.getResult());
                Log.d(TAG, "Boot reschedule complete: " + task.getResult().size() + " habits");
            } else {
                Log.e(TAG, "Boot reschedule failed: could not load habits");
            }
        });
    }
}