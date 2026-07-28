package com.tomersegal.habittracker.activities;

import android.graphics.Color;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.ViewModelProvider;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.tomersegal.habittracker.R;
import com.tomersegal.habittracker.helpers.FirebaseHelper;
import com.tomersegal.habittracker.models.StatisticsViewModel;

import java.util.ArrayList;
import java.util.List;

/**
 * StatisticsActivity - displays statistics about the user's habits.
 * Follows MVVM: this class only handles UI, StatisticsViewModel handles all logic.
 */
public class StatisticsActivity extends AppCompatActivity {

    private StatisticsViewModel viewModel;

    private ProgressBar progressBar;
    private TextView textTotalHabits;
    private TextView textCompletedToday;
    private TextView textBestStreak;
    private TextView textBestStreakName;
    private BarChart barChart;
    private GridLayout heatmapGrid;

    // Cached data for combining rates + names when both arrive
    private List<Float> cachedRates = null;
    private List<String> cachedNames = null;
    private Spinner spinnerRange;
    private TextView textChartTitle;
    private List<Integer> cachedColors = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        setupToolbar();
        initViews();
        setupViewModel();
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void initViews() {
        progressBar = findViewById(R.id.progressBar);
        textTotalHabits = findViewById(R.id.textTotalHabits);
        textCompletedToday = findViewById(R.id.textCompletedToday);
        textBestStreak = findViewById(R.id.textBestStreak);
        textBestStreakName = findViewById(R.id.textBestStreakName);
        barChart = findViewById(R.id.barChart);
        heatmapGrid = findViewById(R.id.heatmapGrid);
        spinnerRange = findViewById(R.id.spinnerRange);
        textChartTitle = findViewById(R.id.textChartTitle);
    }




    private void setupViewModel() {
        FirebaseHelper firebaseHelper = new FirebaseHelper();
        viewModel = new ViewModelProvider(this).get(StatisticsViewModel.class);

        viewModel.getIsLoading().observe(this, isLoading ->
                progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE));

        viewModel.getTotalHabits().observe(this, count ->
                textTotalHabits.setText(String.valueOf(count)));

        viewModel.getCompletedToday().observe(this, count ->
                textCompletedToday.setText(String.valueOf(count)));

        viewModel.getBestStreak().observe(this, streak ->
                textBestStreak.setText(String.valueOf(streak)));

        viewModel.getBestStreakName().observe(this, name -> {
            if (name != null && !name.isEmpty()) {
                textBestStreakName.setText("Best streak: " + name);
            }
        });

        // Both rates and names are needed for the bar chart – cache and draw when both ready
        viewModel.getChartData().observe(this, rates -> {
            cachedRates = rates;
            tryDrawBarChart();
        });

        viewModel.getHabitNames().observe(this, names -> {
            cachedNames = names;
            tryDrawBarChart();
        });

        viewModel.getHeatmap().observe(this, counts -> {
            if (counts != null && !counts.isEmpty()) {
                setupHeatmap(counts);
            }
        });

        viewModel.loadStatistics(firebaseHelper);

        spinnerRange.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                int days = position == 0 ? 7 : position == 1 ? 30 : 3650;
                String[] labels = {"7-Day", "30-Day", "All-Time"};
                textChartTitle.setText(labels[position] + " Completions per Habit");
                viewModel.updateChartRange(days);
            }
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

        viewModel.getHabitColors().observe(this, colors -> {
            cachedColors = colors;
            tryDrawBarChart();
        });
    }

    /**
     * Draw bar chart only when both rates and names have arrived from LiveData.
     */
    private void tryDrawBarChart() {
        if (cachedRates == null || cachedNames == null || cachedColors == null) return;
        setupBarChart(cachedRates, cachedNames, cachedColors);
    }

    // ======== Chart Setup ========

    private void setupBarChart(List<Float> rates, List<String> names, List<Integer> colors) {        List<BarEntry> entries = new ArrayList<>();
        for (int i = 0; i < rates.size(); i++) {
            entries.add(new BarEntry(i, rates.get(i)));
        }

        int textColor = getChartTextColor();

        BarDataSet dataSet = new BarDataSet(entries, "Times Completed");
        dataSet.setColors(colors);
        dataSet.setValueTextSize(10f);
        dataSet.setValueTextColor(textColor);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f);
        barData.setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.valueOf((int) value);
            }
        });

        barChart.setData(barData);
        barChart.setFitBars(true);
        barChart.getDescription().setEnabled(false);
        barChart.setPinchZoom(false);
        barChart.setDrawGridBackground(false);
        barChart.getAxisLeft().setEnabled(false);
        barChart.getAxisRight().setEnabled(false);
        barChart.getLegend().setEnabled(false);

        XAxis xAxis = barChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(names));
        xAxis.setTextColor(textColor);
        xAxis.setDrawLabels(false);

        barChart.getAxisLeft().setTextColor(textColor);
        barChart.invalidate();

        barChart.setOnChartValueSelectedListener(new com.github.mikephil.charting.listener.OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(com.github.mikephil.charting.data.Entry e, com.github.mikephil.charting.highlight.Highlight h) {
                int index = (int) e.getX();
                if (index >= names.size()) return;

                // Create popup
                android.widget.PopupWindow popup = new android.widget.PopupWindow(StatisticsActivity.this);
                TextView tv = new TextView(StatisticsActivity.this);
                int pad = (int)(12 * getResources().getDisplayMetrics().density);
                tv.setPadding(pad, pad, pad, pad);
                tv.setText(names.get(index) + "\n" + (int) e.getY() + " times");
                tv.setTextColor(android.graphics.Color.WHITE);
                tv.setTextSize(14f);

                android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
                bg.setColor(0xDD222222);
                bg.setCornerRadius(16f);
                tv.setBackground(bg);

                popup.setContentView(tv);
                popup.setWidth(android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
                popup.setHeight(android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
                popup.setOutsideTouchable(true);
                popup.setFocusable(true);

                // Show above the tapped bar
                int[] location = new int[2];
                barChart.getLocationOnScreen(location);
                int x = location[0] + (int) h.getDrawX();
                int y = location[1] + (int) h.getDrawY() - 80;
                popup.showAtLocation(barChart, android.view.Gravity.NO_GRAVITY, x, y);
            }

            @Override
            public void onNothingSelected() {}
        });

    }

    /**
     * Builds the heatmap: 28 colored squares in a 7x4 grid.
     * Color intensity = how many habits were completed that day.
     */
    private void setupHeatmap(List<Integer> counts) {
        heatmapGrid.removeAllViews();

        int totalHabits = viewModel.getTotalHabits().getValue() != null
                ? viewModel.getTotalHabits().getValue() : 1;
        if (totalHabits == 0) totalHabits = 1;

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int padding = (int) (48 * getResources().getDisplayMetrics().density);
        int cellSize = (screenWidth - padding) / 7 - 6;

        for (int i = 0; i < counts.size(); i++) {
            View cell = new View(this);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width  = cellSize;
            params.height = cellSize;
            params.setMargins(3, 3, 3, 3);
            params.rowSpec    = GridLayout.spec(i / 7);
            params.columnSpec = GridLayout.spec(i % 7);
            cell.setLayoutParams(params);

            float ratio = (float) counts.get(i) / totalHabits;
            cell.setBackgroundColor(getHeatmapColor(ratio));
            heatmapGrid.addView(cell);
        }
    }

    /**
     * Returns a green color based on completion ratio (0.0 - 1.0).
     */
    private int getHeatmapColor(float ratio) {
        if (ratio <= 0f)    return Color.parseColor("#FFE0E0E0");
        if (ratio < 0.25f)  return Color.parseColor("#FFC8E6C9");
        if (ratio < 0.5f)   return Color.parseColor("#FF81C784");
        if (ratio < 0.75f)  return Color.parseColor("#FF388E3C");
        return                     Color.parseColor("#FF1B5E20");
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private int getChartTextColor() {
        boolean isDark = (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        return isDark ? Color.WHITE : Color.DKGRAY;
    }
}