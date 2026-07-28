package com.tomersegal.habittracker.activities;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.switchmaterial.SwitchMaterial;
import com.tomersegal.habittracker.R;
import com.tomersegal.habittracker.helpers.FirebaseHelper;
import com.tomersegal.habittracker.helpers.PreferencesManager;

public class SettingsActivity extends AppCompatActivity {

    private PreferencesManager preferencesManager;
    private FirebaseHelper firebaseHelper;

    private SwitchMaterial switchNotifications;
    private SwitchMaterial switchDarkMode;
    private TextView textViewDefaultTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        preferencesManager = new PreferencesManager(this);
        firebaseHelper = new FirebaseHelper();

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        switchNotifications  = findViewById(R.id.switchNotifications);
        switchDarkMode       = findViewById(R.id.switchDarkMode);
        textViewDefaultTime  = findViewById(R.id.textViewDefaultTime);

        loadSettings();
        setupListeners();
    }

    private void loadSettings() {
        switchNotifications.setChecked(preferencesManager.isNotificationsEnabled());
        switchDarkMode.setChecked(preferencesManager.isDarkModeEnabled());

        String defaultTime = preferencesManager.getDefaultReminderTime();
        textViewDefaultTime.setText(defaultTime.isEmpty() ? "Not set" : defaultTime);
    }

    private void setupListeners() {
        switchNotifications.setOnCheckedChangeListener((btn, isChecked) -> {
            preferencesManager.setNotificationsEnabled(isChecked);
            Toast.makeText(this,
                    isChecked ? "Notifications enabled" : "Notifications disabled",
                    Toast.LENGTH_SHORT).show();
        });

        switchDarkMode.setOnCheckedChangeListener((btn, isChecked) -> {
            preferencesManager.setDarkModeEnabled(isChecked);
            AppCompatDelegate.setDefaultNightMode(
                    isChecked ? AppCompatDelegate.MODE_NIGHT_YES
                            : AppCompatDelegate.MODE_NIGHT_NO);
            finish(); // go back to MainActivity which will recreate with new theme
        });

        findViewById(R.id.buttonSetDefaultTime).setOnClickListener(v -> showTimePicker());

        findViewById(R.id.buttonClearAll).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("Clear All Habits")
                        .setMessage("This will permanently delete all your habits. Are you sure?")
                        .setPositiveButton("Delete All", (dialog, which) -> clearAllHabits())
                        .setNegativeButton("Cancel", null)
                        .show()
        );
    }

    private void showTimePicker() {
        int hour = 8, minute = 0;
        String current = preferencesManager.getDefaultReminderTime();
        if (!current.isEmpty()) {
            String[] parts = current.split(":");
            hour   = Integer.parseInt(parts[0]);
            minute = Integer.parseInt(parts[1]);
        }

        new android.app.TimePickerDialog(this, (view, h, m) -> {
            String time = String.format(java.util.Locale.getDefault(), "%02d:%02d", h, m);
            preferencesManager.setDefaultReminderTime(time);
            textViewDefaultTime.setText(time);
        }, hour, minute, true).show();
    }

    private void clearAllHabits() {
        firebaseHelper.deleteAllHabits(
                aVoid -> Toast.makeText(this, "All habits deleted", Toast.LENGTH_SHORT).show(),
                e     -> Toast.makeText(this, "Failed to delete habits", Toast.LENGTH_SHORT).show()
        );
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}