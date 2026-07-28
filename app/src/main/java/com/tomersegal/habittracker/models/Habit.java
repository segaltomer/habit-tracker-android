package com.tomersegal.habittracker.models;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * מחלקת Habit - מייצגת הרגל בודד
 * כל הרגל יש לו שם, תיאור, צבע, זמן תזכורת ורשימת תאריכים שבוצע
 */
public class Habit {

    // שדות פרטיים
    private String id;                          // מזהה ייחודי (Firebase)
    private String name;                        // שם ההרגל
    private String description;                 // תיאור ההרגל
    private int color;                          // צבע ההרגל (ערך int של צבע)
    private String reminderTime;                // שעת תזכורת בפורמט "HH:mm"
    private Date createdDate;                   // תאריך יצירה
    private ArrayList<String> completedDates;   // רשימת תאריכים שההרגל בוצע (פורמט "yyyy-MM-dd")

    // פורמט תאריך לשמירה
    private static final SimpleDateFormat DATE_FORMAT =
            new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    /**
     * Constructor ריק - נדרש ל-Firebase
     */
    public Habit() {
        this.completedDates = new ArrayList<>();
        this.createdDate = new Date();
    }

    /**
     * Constructor מלא - יצירת הרגל חדש
     */
    public Habit(String id, String name, String description, int color, String reminderTime) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.color = color;
        this.reminderTime = reminderTime;
        this.createdDate = new Date();
        this.completedDates = new ArrayList<>();
    }

    // ======== Getters & Setters ========

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getColor() {
        return color;
    }

    public void setColor(int color) {
        this.color = color;
    }

    public String getReminderTime() {
        return reminderTime;
    }

    public void setReminderTime(String reminderTime) {
        this.reminderTime = reminderTime;
    }

    public Date getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(Date createdDate) {
        this.createdDate = createdDate;
    }

    public ArrayList<String> getCompletedDates() {
        return completedDates;
    }

    public void setCompletedDates(ArrayList<String> completedDates) {
        this.completedDates = completedDates;
    }

    // ======== פעולות לוגיות ========

    /**
     * סימון ההרגל כבוצע בתאריך מסוים
     * @param date התאריך לסימון (פורמט "yyyy-MM-dd")
     */
    public void markCompleted(String date) {
        if (!completedDates.contains(date)) {
            completedDates.add(date);
        }
    }

    /**
     * ביטול סימון ביצוע בתאריך מסוים
     * @param date התאריך להסרה
     */
    public void unmarkCompleted(String date) {
        completedDates.remove(date);
    }

    /**
     * בדיקה האם ההרגל בוצע היום
     * @return true אם בוצע היום, false אחרת
     */
    public boolean isCompletedToday() {
        String today = DATE_FORMAT.format(new Date());
        return completedDates.contains(today);
    }

    /**
     * חישוב רצף ימים רצופים (streak)
     * @return מספר הימים הרצופים שההרגל בוצע
     */
    public int getStreak() {
        if (completedDates.isEmpty()) return 0;

        int streak = 0;
        Calendar calendar = Calendar.getInstance();

        // אם לא בוצע היום - מתחילים לבדוק מאתמול
        String today = DATE_FORMAT.format(calendar.getTime());
        if (!completedDates.contains(today)) {
            calendar.add(Calendar.DAY_OF_YEAR, -1);
        }

        for (int i = 0; i < 365; i++) {
            String dateStr = DATE_FORMAT.format(calendar.getTime());
            if (completedDates.contains(dateStr)) {
                streak++;
                calendar.add(Calendar.DAY_OF_YEAR, -1);
            } else {
                break;
            }
        }

        return streak;
    }

    /**
     * חישוב אחוז ביצוע בX ימים אחרונים
     * @param days כמה ימים לבדוק
     * @return אחוז ביצוע (0-100)
     */
    public float getCompletionRate(int days) {
        if (days <= 0) return 0;

        Calendar calendar = Calendar.getInstance();
        int completedCount = 0;

        for (int i = 0; i < days; i++) {
            String dateStr = DATE_FORMAT.format(calendar.getTime());
            if (completedDates.contains(dateStr)) {
                completedCount++;
            }
            calendar.add(Calendar.DAY_OF_YEAR, -1);
        }

        return (completedCount * 100.0f) / days;
    }

    /**
     * המרה ל-Map בשביל שמירה ב-Firebase
     * @return Map עם כל הנתונים
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("id", id);
        map.put("name", name);
        map.put("description", description);
        map.put("color", color);
        map.put("reminderTime", reminderTime);
        map.put("createdDate", createdDate);
        map.put("completedDates", completedDates);
        return map;
    }

    /**
     * יצירת אובייקט Habit מ-Map (מ-Firebase)
     * @param map המידע שהתקבל מ-Firebase
     * @return אובייקט Habit חדש
     */
    public static Habit fromMap(Map<String, Object> map) {
        Habit habit = new Habit();
        habit.setId((String) map.get("id"));
        habit.setName((String) map.get("name"));
        habit.setDescription((String) map.get("description"));

        // המרת color (יכול להיות Long או Integer)
        Object colorObj = map.get("color");
        if (colorObj instanceof Long) {
            habit.setColor(((Long) colorObj).intValue());
        } else if (colorObj instanceof Integer) {
            habit.setColor((Integer) colorObj);
        }

        habit.setReminderTime((String) map.get("reminderTime"));

        // המרת createdDate
        Object dateObj = map.get("createdDate");
        if (dateObj instanceof Date) {
            habit.setCreatedDate((Date) dateObj);
        } else if (dateObj instanceof com.google.firebase.Timestamp) {
            habit.setCreatedDate(((com.google.firebase.Timestamp) dateObj).toDate());
        }

        // המרת completedDates
        Object datesObj = map.get("completedDates");
        if (datesObj instanceof ArrayList) {
            habit.setCompletedDates((ArrayList<String>) datesObj);
        }

        return habit;
    }

    @Override
    public String toString() {
        return "Habit{" +
                "name='" + name + '\'' +
                ", streak=" + getStreak() +
                ", completedToday=" + isCompletedToday() +
                '}';
    }
}