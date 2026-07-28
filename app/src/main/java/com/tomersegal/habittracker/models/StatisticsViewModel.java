package com.tomersegal.habittracker.models;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.tomersegal.habittracker.helpers.FirebaseHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * StatisticsViewModel - handles all statistics logic, separate from the UI.
 * Follows MVVM architecture: StatisticsActivity observes LiveData from here.
 */
public class StatisticsViewModel extends ViewModel {

    private static final SimpleDateFormat DATE_FORMAT =
            new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    private final MutableLiveData<Integer>      totalHabits    = new MutableLiveData<>(0);
    private final MutableLiveData<Integer>      completedToday = new MutableLiveData<>(0);
    private final MutableLiveData<Integer>      bestStreak     = new MutableLiveData<>(0);
    private final MutableLiveData<String>       bestStreakName = new MutableLiveData<>("");
    private final MutableLiveData<List<Float>>  chartData = new MutableLiveData<>();
    private final MutableLiveData<List<Integer>> heatmap      = new MutableLiveData<>();
    private final MutableLiveData<List<String>> habitNames    = new MutableLiveData<>();
    private final MutableLiveData<Boolean>      isLoading     = new MutableLiveData<>(false);



    public LiveData<Integer>       getTotalHabits()    { return totalHabits; }
    public LiveData<Integer>       getCompletedToday() { return completedToday; }
    public LiveData<Integer>       getBestStreak()     { return bestStreak; }
    public LiveData<String>        getBestStreakName()  { return bestStreakName; }
    public LiveData<List<Float>>   getChartData()    { return chartData; }
    public LiveData<List<Integer>> getHeatmap()        { return heatmap; }
    public LiveData<List<String>>  getHabitNames()     { return habitNames; }
    public LiveData<Boolean>       getIsLoading()      { return isLoading; }
    // Add this field at the top with the others:
    private List<Habit> cachedHabits = new ArrayList<>();
    private final MutableLiveData<List<Integer>> habitColors = new MutableLiveData<>();
    public LiveData<List<Integer>> getHabitColors() { return habitColors; }
    /**
     * Load all habits from Firebase and compute all statistics.
     * Called once from StatisticsActivity.onCreate().
     */
    public void loadStatistics(FirebaseHelper firebaseHelper) {
        isLoading.setValue(true);

        firebaseHelper.loadAllHabits(task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                isLoading.setValue(false);
                return;
            }

            List<Habit> habits = task.getResult();

            // 1. Total habits
            totalHabits.setValue(habits.size());

            // 2. Completed today
            int doneToday = 0;
            for (Habit h : habits) {
                if (h.isCompletedToday()) doneToday++;
            }
            completedToday.setValue(doneToday);

            // 3. Best streak across all habits
            int maxStreak = 0;
            String maxName = "";
            for (Habit h : habits) {
                int s = h.getStreak();
                if (s > maxStreak) {
                    maxStreak = s;
                    maxName = h.getName();
                }
            }
            bestStreak.setValue(maxStreak);
            bestStreakName.setValue(maxName);

            // 4. Habit names for bar chart labels (truncated to 8 chars)
            List<String> names = new ArrayList<>();
            for (Habit h : habits) {
                String name = h.getName();
                names.add(name.length() > 8 ? name.substring(0, 8) + "…" : name);
            }
            habitNames.setValue(names);

            List<Integer> colors = new ArrayList<>();
            for (Habit h : habits) {
                colors.add(h.getColor() != 0 ? h.getColor() : 0xFF1E88E5);
            }
            habitColors.setValue(colors);

            // 5. Chart data - counts per habit for selected range
            cachedHabits = habits;
            chartData.setValue(computeCounts(habits, 7));

            // 6. Heatmap: last 28 days, value = number of habits completed each day
            heatmap.setValue(computeHeatmap(habits, 28));

            isLoading.setValue(false);
        });
    }

    private List<Float> computeCounts(List<Habit> habits, int days) {
        List<Float> counts = new ArrayList<>();
        for (Habit h : habits) {
            Calendar cal = Calendar.getInstance();
            int count = 0;
            for (int i = 0; i < days; i++) {
                String dateStr = DATE_FORMAT.format(cal.getTime());
                if (h.getCompletedDates().contains(dateStr)) count++;
                cal.add(Calendar.DAY_OF_YEAR, -1);
            }
            counts.add((float) count);
        }
        return counts;
    }

    // Called from Activity when dropdown changes
    public void updateChartRange(int days) {
        chartData.setValue(computeCounts(cachedHabits, days));
    }

    private List<Integer> computeHeatmap(List<Habit> habits, int days) {
        List<Integer> counts = new ArrayList<>();
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -(days - 1));

        for (int i = 0; i < days; i++) {
            String dateStr = DATE_FORMAT.format(cal.getTime());
            int count = 0;
            for (Habit h : habits) {
                if (h.getCompletedDates().contains(dateStr)) count++;
            }
            counts.add(count);
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return counts;
    }
}