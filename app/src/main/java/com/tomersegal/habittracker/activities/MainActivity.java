package com.tomersegal.habittracker.activities;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import com.tomersegal.habittracker.helpers.PreferencesManager;
import com.tomersegal.habittracker.receivers.AlarmReceiver;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.Menu;
import android.view.MenuItem;
import androidx.appcompat.widget.Toolbar;
import com.tomersegal.habittracker.activities.SettingsActivity;
import com.tomersegal.habittracker.activities.StatisticsActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.tomersegal.habittracker.R;
import com.tomersegal.habittracker.adapters.HabitAdapter;
import com.tomersegal.habittracker.helpers.FirebaseHelper;
import com.tomersegal.habittracker.models.Habit;
import com.tomersegal.habittracker.receivers.NetworkReceiver;

import java.util.ArrayList;
import java.util.List;

/**
 * MainActivity - The main screen of the application.
 * Displays a list of all habits.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    // UI Components
    private RecyclerView recyclerView;
    private HabitAdapter habitAdapter;
    private LinearLayout emptyView;  // Changed from TextView to LinearLayout
    private ProgressBar progressBar;
    private FloatingActionButton fabAdd;

    // Data
    private final List<Habit> habitList = new ArrayList<>();
    private FirebaseHelper firebaseHelper;
    private NetworkReceiver networkReceiver;
    private com.google.android.material.snackbar.Snackbar offlineSnackbar;
    private List<Habit> allHabits = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Restore dark mode preference on every launch
        PreferencesManager prefs = new PreferencesManager(this);
        AppCompatDelegate.setDefaultNightMode(
                prefs.isDarkModeEnabled()
                        ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_NO
        );

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialization
        initViews();


        initData();
        setupRecyclerView();
        setupListeners();
        setupNetworkReceiver();
        requestPermissions();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh data when returning to the screen
        loadHabits();
    }

    /**
     * Initialize UI Views
     */
    private void initViews() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        recyclerView = findViewById(R.id.recyclerViewHabits);
        emptyView = findViewById(R.id.textViewEmpty);  // This is now a LinearLayout
        progressBar = findViewById(R.id.progressBar);
        fabAdd = findViewById(R.id.fabAdd);
    }

    /**
     * Initialize data helpers
     */
    private void initData() {
        firebaseHelper = new FirebaseHelper();
    }



    private void loadHabits() {
        if (firebaseHelper == null) {
            Log.e(TAG, "FirebaseHelper not initialized in loadHabits");
            return;
        }

        Log.d(TAG, "Starting to load habits...");
        progressBar.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
        emptyView.setVisibility(View.GONE);

        // Use the OnCompleteListener to handle both success and failure
        firebaseHelper.loadAllHabits(task -> {
            progressBar.setVisibility(View.GONE); // Hide progress bar when loading is done

            if (task.isSuccessful()) {
                List<Habit> loadedHabits = task.getResult();
                Log.d(TAG, "Successfully loaded " + (loadedHabits != null ? loadedHabits.size() : 0) + " habits.");

                if (loadedHabits != null) {
                    habitList.clear();
                    habitList.addAll(loadedHabits);
                    allHabits.clear();
                    allHabits.addAll(loadedHabits);
                    habitAdapter.notifyDataSetChanged();
                }

            } else {
                // Handle the error
                Log.e(TAG, "Failed to load habits.", task.getException());
                Toast.makeText(MainActivity.this, "Failed to load habits.", Toast.LENGTH_LONG).show();
            }

            updateEmptyView(); // Update the view that says "No habits yet"
        });
    }

    /**
     * Shows or hides the "empty list" message.
     */
    private void updateEmptyView() {
        if (habitList.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
        }
    }

    /**
     * Set up listeners for buttons
     */
    private void setupListeners() {
        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEditHabitActivity.class);
            startActivity(intent);
        });

    }
    /**
     * Setup the RecyclerView with its adapter
     */
    private void setupRecyclerView() {
        habitAdapter = new HabitAdapter(habitList);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(habitAdapter);
        recyclerView.setHasFixedSize(true);

        // Add delete listener
        habitAdapter.setOnHabitDeleteListener((habit, position) -> {
            deleteHabit(habit, position);
        });

        habitAdapter.setOnHabitCheckListener((habit, isChecked) -> {
            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    .format(new java.util.Date());
            if (isChecked) {
                firebaseHelper.markHabitCompleted(habit.getId(), today,
                        aVoid -> {
                            habit.markCompleted(today);
                            habitAdapter.notifyDataSetChanged();
                        },
                        e -> Toast.makeText(this, "Failed to update habit", Toast.LENGTH_SHORT).show()
                );
            } else {
                firebaseHelper.unmarkHabitCompleted(habit.getId(), today,
                        aVoid -> {
                            habit.unmarkCompleted(today);
                            habitAdapter.notifyDataSetChanged();
                        },
                        e -> Toast.makeText(this, "Failed to update habit", Toast.LENGTH_SHORT).show()
                );
            }
        });

        habitAdapter.setOnHabitClickListener(habit -> {
            Intent intent = new Intent(this, AddEditHabitActivity.class);
            intent.putExtra(AddEditHabitActivity.EXTRA_HABIT_ID, habit.getId());
            startActivity(intent);
        });

    }

    /**
     * Delete a habit from Firebase and the list
     */
    private void deleteHabit(Habit habit, int position) {
        if (habit.getId() == null || habit.getId().isEmpty()) {
            Toast.makeText(this, "Cannot delete habit: Invalid ID", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        firebaseHelper.deleteHabit(
                habit.getId(),
                aVoid -> {
                    // Success
                    progressBar.setVisibility(View.GONE);
                    habitList.remove(position);
                    habitAdapter.notifyItemRemoved(position);
                    updateEmptyView();
                    Toast.makeText(MainActivity.this, "Habit deleted", Toast.LENGTH_SHORT).show();
                },
                e -> {
                    // Failure
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(MainActivity.this, "Failed to delete habit: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    Log.e(TAG, "Error deleting habit", e);
                }
        );


    }
    private void requestPermissions() {
        // Notification permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 1001);
            }
        }

        // Exact alarm permission (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (!alarmManager.canScheduleExactAlarms()) {
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("Permission Required")
                        .setMessage("To send you habit reminders at the exact time you set, please enable 'Alarms & Reminders' for this app.")
                        .setPositiveButton("Open Settings", (dialog, which) -> {
                            Intent intent = new Intent(
                                    android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                            startActivity(intent);
                        })
                        .setNegativeButton("Not Now", null)
                        .show();
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);

        MenuItem searchItem = menu.findItem(R.id.action_search);
        androidx.appcompat.widget.SearchView searchView =
                (androidx.appcompat.widget.SearchView) searchItem.getActionView();

        searchView.setQueryHint("Search habits...");
        searchView.setOnQueryTextListener(new androidx.appcompat.widget.SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) { return false; }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterHabits(newText);
                return true;
            }
        });
        searchView.setMaxWidth(Integer.MAX_VALUE);

        // Clear filter when search is closed
        searchItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
            @Override
            public boolean onMenuItemActionExpand(MenuItem item) { return true; }

            @Override
            public boolean onMenuItemActionCollapse(MenuItem item) {
                filterHabits("");
                return true;
            }

        });

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        } else if (id == R.id.action_statistics) {
            startActivity(new Intent(this, StatisticsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void setupNetworkReceiver() {
        networkReceiver = new NetworkReceiver();

        NetworkReceiver.setNetworkListener(new NetworkReceiver.NetworkListener() {
            @Override
            public void onNetworkRestored() {
                if (offlineSnackbar != null) offlineSnackbar.dismiss();
                com.google.android.material.snackbar.Snackbar
                        .make(recyclerView, "Back online – syncing...",
                                com.google.android.material.snackbar.Snackbar.LENGTH_SHORT)
                        .show();
                loadHabits(); // re-sync from Firebase
            }

            @Override
            public void onNetworkLost() {
                offlineSnackbar = com.google.android.material.snackbar.Snackbar
                        .make(recyclerView, "No internet connection",
                                com.google.android.material.snackbar.Snackbar.LENGTH_INDEFINITE);
                offlineSnackbar.show();
            }
        });

        android.content.IntentFilter filter = new android.content.IntentFilter(
                android.net.ConnectivityManager.CONNECTIVITY_ACTION);
        registerReceiver(networkReceiver, filter);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (networkReceiver != null) {
            unregisterReceiver(networkReceiver);
        }
        NetworkReceiver.setNetworkListener(null);
    }
    private void filterHabits(String query) {
        habitList.clear();
        if (query.isEmpty()) {
            habitList.addAll(allHabits);
        } else {
            String lower = query.toLowerCase();
            for (Habit h : allHabits) {
                if (h.getName().toLowerCase().contains(lower) ||
                        (h.getDescription() != null && h.getDescription().toLowerCase().contains(lower))) {
                    habitList.add(h);
                }
            }
        }
        habitAdapter.notifyDataSetChanged();
        updateEmptyView();
    }
}