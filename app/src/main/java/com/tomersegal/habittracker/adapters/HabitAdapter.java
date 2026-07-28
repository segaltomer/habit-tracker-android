package com.tomersegal.habittracker.adapters;

import android.app.AlertDialog;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.tomersegal.habittracker.R;
import com.tomersegal.habittracker.models.Habit;

import java.util.List;

public class HabitAdapter extends RecyclerView.Adapter<HabitAdapter.HabitViewHolder> {

    private final List<Habit> habitList;
    private OnHabitDeleteListener deleteListener;
    private OnHabitCheckListener checkListener;

    public interface OnHabitDeleteListener {
        void onHabitDelete(Habit habit, int position);
    }

    // New: callback when checkbox is toggled
    public interface OnHabitCheckListener {
        void onHabitCheck(Habit habit, boolean isChecked);
    }

    public interface OnHabitClickListener {
        void onHabitClick(Habit habit);
    }

    private OnHabitClickListener clickListener;

    public void setOnHabitClickListener(OnHabitClickListener listener) {
        this.clickListener = listener;
    }

    public HabitAdapter(List<Habit> habitList) {
        this.habitList = habitList;
    }

    public void setOnHabitDeleteListener(OnHabitDeleteListener listener) {
        this.deleteListener = listener;
    }

    public void setOnHabitCheckListener(OnHabitCheckListener listener) {
        this.checkListener = listener;
    }

    @NonNull
    @Override
    public HabitViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_habit, parent, false);
        return new HabitViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HabitViewHolder holder, int position) {
        holder.bind(habitList.get(position), position);
    }

    @Override
    public int getItemCount() {
        return habitList.size();
    }

    class HabitViewHolder extends RecyclerView.ViewHolder {
        private final TextView textViewHabitName;
        private final TextView textViewHabitDescription;
        private final TextView textViewStreak;
        private final CheckBox checkBoxCompleted;
        private final View viewColorIndicator;
        private final TextView textViewReminderTime;

        public HabitViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewHabitName        = itemView.findViewById(R.id.textViewHabitName);
            textViewHabitDescription = itemView.findViewById(R.id.textViewHabitDescription);
            textViewStreak           = itemView.findViewById(R.id.textViewStreak);
            checkBoxCompleted        = itemView.findViewById(R.id.checkBoxCompleted);
            viewColorIndicator       = itemView.findViewById(R.id.viewColorIndicator);
            textViewReminderTime = itemView.findViewById(R.id.textViewReminderTime);
        }

        public void bind(Habit habit, int position) {
            textViewHabitName.setText(habit.getName());
            textViewHabitDescription.setText(habit.getDescription());


            // Color indicator
            if (habit.getColor() != 0) {
                viewColorIndicator.setBackgroundColor(habit.getColor());
            }

            // Streak display
            int streak = habit.getStreak();
            if (streak > 0) {
                textViewStreak.setText("🔥 " + streak + (streak == 1 ? " day streak" : " days streak"));
            } else {
                textViewStreak.setText("No streak yet – start today!");
            }

            // Checkbox – must remove listener before setting state to avoid triggering it
            checkBoxCompleted.setOnCheckedChangeListener(null);
            checkBoxCompleted.setChecked(habit.isCompletedToday());
            checkBoxCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (checkListener != null) {
                    checkListener.onHabitCheck(habit, isChecked);
                }
            });

            // Long press to delete
            itemView.setOnLongClickListener(v -> {
                showDeleteDialog(habit, position);
                return true;
            });

            itemView.setOnClickListener(v -> {
                if (clickListener != null) clickListener.onHabitClick(habit);
            });

            String reminder = habit.getReminderTime();
            if (reminder != null && !reminder.isEmpty()) {
                textViewReminderTime.setText("⏰ Daily at " + reminder);
            } else {
                textViewReminderTime.setText("⏰ No reminder");
            }

        }

        private void showDeleteDialog(Habit habit, int position) {
            new AlertDialog.Builder(itemView.getContext())
                    .setTitle("Delete Habit")
                    .setMessage("Are you sure you want to delete '" + habit.getName() + "'?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        if (deleteListener != null) {
                            deleteListener.onHabitDelete(habit, position);
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }
    }
}