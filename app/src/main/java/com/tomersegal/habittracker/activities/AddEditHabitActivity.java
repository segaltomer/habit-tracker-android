package com.tomersegal.habittracker.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.tomersegal.habittracker.R;
import com.tomersegal.habittracker.helpers.FirebaseHelper;
import com.tomersegal.habittracker.helpers.NotificationHelper;
import com.tomersegal.habittracker.helpers.PreferencesManager;
import com.tomersegal.habittracker.models.Habit;

/**
 * AddEditHabitActivity - Screen for adding a new habit or editing an existing one
 */
public class AddEditHabitActivity extends AppCompatActivity {

    private static final String TAG = "AddEditHabitActivity";
    public static final String EXTRA_HABIT_ID = "extra_habit_id";

    // UI Components
    private EditText editTextName;
    private EditText editTextDescription;
    private Button buttonSave;
    private Toolbar toolbar;

    // Data
    private FirebaseHelper firebaseHelper;
    private String habitId; // null for new habit, set for editing
    private boolean isEditMode = false;
    private TextView textViewReminderTime;
    private String selectedReminderTime = ""; // stores "HH:mm"
    private View selectedColorView;
    private int selectedColor = 0xFF1E88E5; // default blue
    private Button buttonDelete;
    private Habit originalHabit;
    private boolean hasChanges = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_habit);

        initViews();
        initData();
        setupToolbar();
        setupListeners();

        // Check if we're editing an existing habit
        checkEditMode();
    }

    /**
     * Initialize UI Views
     */
    private void initViews() {
        textViewReminderTime = findViewById(R.id.textViewReminderTime);
        toolbar = findViewById(R.id.toolbar);
        editTextName = findViewById(R.id.editTextHabitName);
        editTextDescription = findViewById(R.id.editTextHabitDescription);
        buttonSave = findViewById(R.id.buttonSave);
        setupColorPalette();
        buttonDelete = findViewById(R.id.buttonDelete);
    }

    /**
     * Initialize data helpers
     */
    private void initData() {
        firebaseHelper = new FirebaseHelper();
    }

    /**
     * Setup the toolbar with back button
     */
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
    }

    /**
     * Check if we're in edit mode (editing existing habit)
     */

    private void checkEditMode() {
        habitId = getIntent().getStringExtra(EXTRA_HABIT_ID);
        if (habitId != null) {
            isEditMode = true;
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle(R.string.edit_habit_title);
            }
            loadHabitData();
        } else {
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle(R.string.add_habit_title);
            }
            PreferencesManager prefs = new PreferencesManager(this);
            String defaultTime = prefs.getDefaultReminderTime();
            if (!defaultTime.isEmpty()) {
                selectedReminderTime = defaultTime;
                textViewReminderTime.setText(defaultTime);
            }
        }
        // Now isEditMode is correctly set
        buttonDelete.setVisibility(isEditMode ? View.VISIBLE : View.GONE);
    }

    /**
     * Load existing habit data for editing
     */
    private void loadHabitData() {
        firebaseHelper.loadHabitById(habitId,
                habit -> {
                    editTextName.setText(habit.getName());
                    editTextDescription.setText(habit.getDescription());
                    if (habit.getReminderTime() != null && !habit.getReminderTime().isEmpty()) {
                        selectedReminderTime = habit.getReminderTime();
                        textViewReminderTime.setText(selectedReminderTime);
                    }
                    if (habit.getColor() != 0) {
                        selectedColor = habit.getColor();
                        highlightColor(selectedColor);
                    }
                    // Reset flag – setText above triggered watchers, ignore those changes
                    hasChanges = false;
                    originalHabit = habit;
                },
                e -> Toast.makeText(this, "Failed to load habit", Toast.LENGTH_SHORT).show()
        );
    }
    /**
     * Setup listeners for buttons
     */
    private void setupListeners() {
        buttonSave.setOnClickListener(v -> saveHabit());
        findViewById(R.id.buttonSetTime).setOnClickListener(v -> showTimePicker());
        buttonDelete.setOnClickListener(v -> {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Delete Habit")
                    .setMessage("Are you sure you want to delete this habit? This cannot be undone.")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        firebaseHelper.deleteHabit(habitId,
                                aVoid -> {
                                    Toast.makeText(this, "Habit deleted", Toast.LENGTH_SHORT).show();
                                    finish();
                                },
                                e -> Toast.makeText(this, "Failed to delete", Toast.LENGTH_SHORT).show()
                        );
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
        editTextName.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { hasChanges = true; }
            public void afterTextChanged(android.text.Editable s) {}
        });
        editTextDescription.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { hasChanges = true; }
            public void afterTextChanged(android.text.Editable s) {}
        });
    }
    private void showTimePicker() {
        int hour = 8, minute = 0;

        // If already set, pre-fill the picker with current value
        if (!selectedReminderTime.isEmpty()) {
            String[] parts = selectedReminderTime.split(":");
            hour   = Integer.parseInt(parts[0]);
            minute = Integer.parseInt(parts[1]);
        }

        new android.app.TimePickerDialog(this, (view, h, m) -> {
            selectedReminderTime = String.format(java.util.Locale.getDefault(), "%02d:%02d", h, m);
            textViewReminderTime.setText(selectedReminderTime);
        }, hour, minute, true).show(); // true = 24h format
    }
    /**
     * Save the habit (create new or update existing)
     */
    private void saveHabit() {
        // Get input values
        String name = editTextName.getText().toString().trim();
        String description = editTextDescription.getText().toString().trim();

        // Validate input
        if (TextUtils.isEmpty(name)) {
            editTextName.setError(getString(R.string.error_name_required));
            editTextName.requestFocus();
            return;
        }

        // Create Habit object
        Habit habit = isEditMode && originalHabit != null ? originalHabit : new Habit();
        habit.setName(name);
        habit.setReminderTime(selectedReminderTime);
        habit.setDescription(description);
        habit.setColor(selectedColor);

        // Save to Firebase
        if (isEditMode) {
            // Update existing habit
            habit.setId(habitId);
            updateHabit(habit);
        } else {
            // Create new habit
            createHabit(habit);
        }
    }

    /**
     * Create a new habit in Firebase
     */
    private void createHabit(Habit habit) {
        firebaseHelper.addHabit(habit, task -> {
            if (task.isSuccessful()) {
                String habitId = task.getResult().getId();
                habit.setId(habitId);
                new NotificationHelper(this).scheduleHabitReminder(habit); // ← add here
                Toast.makeText(this, R.string.habit_added_success, Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, R.string.error_saving, Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * Update an existing habit in Firebase
     */
    private void updateHabit(Habit habit) {
        firebaseHelper.updateHabit(habit, task -> {
            if (task.isSuccessful()) {
                new NotificationHelper(this).scheduleHabitReminder(habit); // ← add here
                Toast.makeText(this, R.string.habit_updated_success, Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, R.string.error_saving, Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * Handle toolbar back button
     */
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            confirmExit();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void setupColorPalette() {
        LinearLayout palette = findViewById(R.id.colorPaletteLayout);
        int[] colors = {
                0xFF1E88E5, // blue
                0xFF43A047, // green
                0xFFE53935, // red
                0xFF8E24AA, // purple
                0xFFFB8C00, // orange
                0xFFD81B60, // pink
                0xFF00897B, // teal
                0xFFFFD835, // yellow
                0xFF6D4C41, // brown
                0xFF00ACC1, // cyan
                0xFF7CB342, // light green
                0xFFE64A19, // deep orange
                0xFF5E35B1, // deep purple
                0xFF039BE5, // light blue
                0xFF00897B, // green teal
                0xFF546E7A  // blue grey
        };

        int sizeDp = 40;
        int sizePx = (int) (sizeDp * getResources().getDisplayMetrics().density);
        int marginPx = (int) (6 * getResources().getDisplayMetrics().density);

        for (int color : colors) {
            View circle = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(sizePx, sizePx);
            params.setMargins(marginPx, 0, marginPx, 0);
            circle.setLayoutParams(params);

            // Draw circle shape
            android.graphics.drawable.GradientDrawable drawable =
                    new android.graphics.drawable.GradientDrawable();
            drawable.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            drawable.setColor(color);
            circle.setBackground(drawable);

            circle.setOnClickListener(v -> {
                selectedColor = color;
                // Remove border from previous selection
                if (selectedColorView != null) {
                    android.graphics.drawable.GradientDrawable prev =
                            new android.graphics.drawable.GradientDrawable();
                    prev.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                    prev.setColor((int) selectedColorView.getTag());
                    selectedColorView.setBackground(prev);
                }
                // Add border to selected
                android.graphics.drawable.GradientDrawable selected =
                        new android.graphics.drawable.GradientDrawable();
                selected.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                selected.setColor(color);
                selected.setStroke(4, 0xFF000000);
                circle.setBackground(selected);
                selectedColorView = circle;
            });

            circle.setTag(color);
            palette.addView(circle);
        }

        // Select default color (first one)
        palette.post(() -> palette.getChildAt(0).performClick());
    }

    private void highlightColor(int color) {
        LinearLayout palette = findViewById(R.id.colorPaletteLayout);
        for (int i = 0; i < palette.getChildCount(); i++) {
            View child = palette.getChildAt(i);
            if ((int) child.getTag() == color) {
                child.performClick();
                break;
            }
        }
    }
    private void confirmExit() {
        if (!hasChanges) {
            finish();
            return;
        }
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Discard Changes?")
                .setMessage("You have unsaved changes. Are you sure you want to go back?")
                .setPositiveButton("Discard", (dialog, which) -> finish())
                .setNegativeButton("Keep Editing", null)
                .show();
    }
    @Override
    public void onBackPressed() {
        confirmExit();
    }
}