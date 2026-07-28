package com.tomersegal.habittracker.models;

import java.util.ArrayList;
import java.util.List;

/**
 * HabitManager - מחלקת Singleton לניהול כל ההרגלים באפליקציה
 *
 * מחלקה זו מספקת נקודת גישה מרכזית לכל ההרגלים.
 * כל Activity או מחלקה אחרת יכולה לקבל את המופע היחיד דרך getInstance().
 *
 * שימוש:
 *   HabitManager.getInstance().addHabit(habit);
 *   List<Habit> habits = HabitManager.getInstance().getAllHabits();
 */
public class HabitManager {

    // המופע היחיד של המחלקה (Singleton Pattern)
    private static HabitManager instance;

    // רשימת כל ההרגלים
    private ArrayList<Habit> habits;

    /**
     * Constructor פרטי - מונע יצירה ישירה של אובייקטים
     */
    private HabitManager() {
        habits = new ArrayList<>();
    }

    /**
     * קבלת המופע היחיד של HabitManager
     * אם לא קיים - יוצר אותו, אחרת מחזיר את הקיים
     */
    public static synchronized HabitManager getInstance() {
        if (instance == null) {
            instance = new HabitManager();
        }
        return instance;
    }

    // ======== פעולות CRUD (Create, Read, Update, Delete) ========

    /**
     * הוספת הרגל חדש לרשימה
     * @param habit ההרגל להוספה
     */
    public void addHabit(Habit habit) {
        if (habit != null && !habits.contains(habit)) {
            habits.add(habit);
        }
    }

    /**
     * הסרת הרגל לפי ID
     * @param habitId מזהה ההרגל למחיקה
     * @return true אם ההרגל נמחק, false אם לא נמצא
     */
    public boolean removeHabit(String habitId) {
        for (int i = 0; i < habits.size(); i++) {
            if (habits.get(i).getId().equals(habitId)) {
                habits.remove(i);
                return true;
            }
        }
        return false;
    }

    /**
     * עדכון הרגל קיים
     * @param updatedHabit ההרגל המעודכן
     * @return true אם עודכן, false אם לא נמצא
     */
    public boolean updateHabit(Habit updatedHabit) {
        for (int i = 0; i < habits.size(); i++) {
            if (habits.get(i).getId().equals(updatedHabit.getId())) {
                habits.set(i, updatedHabit);
                return true;
            }
        }
        return false;
    }

    /**
     * קבלת הרגל לפי ID
     * @param habitId המזהה של ההרגל
     * @return אובייקט Habit או null אם לא נמצא
     */
    public Habit getHabitById(String habitId) {
        for (Habit habit : habits) {
            if (habit.getId().equals(habitId)) {
                return habit;
            }
        }
        return null;
    }

    /**
     * קבלת כל ההרגלים
     * @return רשימה של כל ההרגלים
     */
    public List<Habit> getAllHabits() {
        return new ArrayList<>(habits);  // מחזירים עותק כדי למנוע שינויים ישירים
    }

    /**
     * קבלת הרגלים שטרם בוצעו היום
     * @return רשימת הרגלים שעדיין לא סומנו כבוצעו היום
     */
    public List<Habit> getHabitsForToday() {
        List<Habit> todayHabits = new ArrayList<>();
        for (Habit habit : habits) {
            if (!habit.isCompletedToday()) {
                todayHabits.add(habit);
            }
        }
        return todayHabits;
    }

    /**
     * קבלת הרגלים שכבר בוצעו היום
     * @return רשימת הרגלים שסומנו כבוצעו היום
     */
    public List<Habit> getCompletedHabitsToday() {
        List<Habit> completedHabits = new ArrayList<>();
        for (Habit habit : habits) {
            if (habit.isCompletedToday()) {
                completedHabits.add(habit);
            }
        }
        return completedHabits;
    }

    /**
     * קבלת כמות ההרגלים הכוללת
     * @return מספר ההרגלים
     */
    public int getHabitsCount() {
        return habits.size();
    }

    /**
     * בדיקה האם יש הרגלים
     * @return true אם אין הרגלים, false אחרת
     */
    public boolean isEmpty() {
        return habits.isEmpty();
    }

    /**
     * ניקוי כל ההרגלים (למחיקה כללית)
     * שימוש זהיר! פעולה זו לא ניתנת לביטול
     */
    public void clearAllHabits() {
        habits.clear();
    }

    /**
     * החלפת רשימת ההרגלים (שימושי כשטוענים מ-Firebase)
     * @param newHabits רשימה חדשה של הרגלים
     */
    public void setHabits(List<Habit> newHabits) {
        habits.clear();
        if (newHabits != null) {
            habits.addAll(newHabits);
        }
    }

    /**
     * קבלת סטטיסטיקות כלליות
     * @return מפה עם נתונים סטטיסטיים
     */
    public HabitStatistics getStatistics() {
        int totalHabits = habits.size();
        int completedToday = getCompletedHabitsToday().size();
        int pendingToday = getHabitsForToday().size();

        // חיפוש הרגל עם הרצף הארוך ביותר
        int maxStreak = 0;
        String maxStreakHabitName = "";

        for (Habit habit : habits) {
            int streak = habit.getStreak();
            if (streak > maxStreak) {
                maxStreak = streak;
                maxStreakHabitName = habit.getName();
            }
        }

        return new HabitStatistics(totalHabits, completedToday, pendingToday,
                maxStreak, maxStreakHabitName);
    }

    /**
     * מחלקה פנימית לאחסון סטטיסטיקות
     */
    public static class HabitStatistics {
        public int totalHabits;
        public int completedToday;
        public int pendingToday;
        public int maxStreak;
        public String maxStreakHabitName;

        public HabitStatistics(int totalHabits, int completedToday, int pendingToday,
                               int maxStreak, String maxStreakHabitName) {
            this.totalHabits = totalHabits;
            this.completedToday = completedToday;
            this.pendingToday = pendingToday;
            this.maxStreak = maxStreak;
            this.maxStreakHabitName = maxStreakHabitName;
        }
    }
}