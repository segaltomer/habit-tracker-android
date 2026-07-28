# HabitTracker

An Android habit-tracking app in **Java**, backed by **Firebase Firestore**, with daily reminder
notifications, offline detection, and a statistics screen built on **MVVM + LiveData**.

Create daily habits, tick them off as you go, get a reminder at a time you choose, and watch the
streaks build up.

<p align="center">
  <img src="docs/main-list.png" width="250" alt="Habit list">
  &nbsp;
  <img src="docs/statistics.png" width="250" alt="Statistics screen">
</p>

---

## Features

- **Habit management** — create, edit and delete habits, each with a name, description, colour and
  reminder time
- **Daily completion** — tick a habit off for today straight from the list
- **Streaks** — consecutive-day counts, computed from the completion history
- **Statistics** — totals, best streak, a bar chart over 7 days / 30 days / all time, and a 28-day
  heatmap
- **Reminders** — per-habit daily notifications, rescheduled automatically after device reboot
- **Offline awareness** — detects connectivity loss and re-syncs when the connection returns
- **Search** — filter habits by name or description
- **Settings** — notification toggle, default reminder time, dark mode

## Screens

| Screen | Contents |
| --- | --- |
| `MainActivity` | Habit list in a `RecyclerView` with Material cards, `SearchView`, per-habit completion checkbox, FAB to add |
| `AddEditHabitActivity` | Form for a habit — name, description, `TimePicker` for the reminder, horizontal colour palette |
| `StatisticsActivity` | Three summary cards, range-selectable bar chart, and a 4×7 heatmap of the last 28 days |
| `SettingsActivity` | Notification toggle, default reminder time, dark mode toggle |

| Add / edit a habit | Search | Delete confirmation |
| --- | --- | --- |
| <img src="docs/add-habit.png" width="230" alt="Add new habit"> | <img src="docs/search.png" width="230" alt="Searching habits"> | <img src="docs/delete-confirm.png" width="230" alt="Delete confirmation dialog"> |

### Dark mode

Themed with `values-night` resources and toggled from settings — the preference persists in
`SharedPreferences`.

| | | |
| --- | --- | --- |
| <img src="docs/main-list-dark.png" width="230" alt="Habit list, dark"> | <img src="docs/statistics-dark.png" width="230" alt="Statistics, dark"> | <img src="docs/settings-dark.png" width="230" alt="Settings, dark"> |

## Architecture

The statistics screen is the part built to MVVM: `StatisticsActivity` holds no calculation logic at
all, it only observes `LiveData` and renders.

```
StatisticsActivity  ──observes──>  StatisticsViewModel
                                     ├── totalHabits      LiveData<Integer>
                                     ├── completedToday   LiveData<Integer>
                                     ├── bestStreak       LiveData<Integer>
                                     ├── chartData        LiveData<...>
                                     └── heatmap          LiveData<...>   28 days
```

Classes, by role:

| Class | Role |
| --- | --- |
| `Habit` | Data model for a single habit, plus the streak and completion-rate logic |
| `HabitManager` | Singleton holding the in-memory habit list |
| `FirebaseHelper` | All Firestore CRUD, isolating cloud access from the UI |
| `StatisticsViewModel` | Every statistic, computed away from the view layer |
| `NotificationHelper` | Notification channel setup and `AlarmManager` scheduling |
| `PreferencesManager` | `SharedPreferences` wrapper for user settings |
| `AlarmReceiver` | `BroadcastReceiver` for reminder alarms and `BOOT_COMPLETED` |
| `NetworkReceiver` | `BroadcastReceiver` for connectivity changes |
| `HabitAdapter` | `RecyclerView` adapter for the habit list |

<p align="center">
  <img src="docs/uml.png" width="900" alt="UML class diagram">
</p>

### Two details worth calling out

**Streaks.** `Habit.getStreak()` counts backwards from today — or from yesterday, if today isn't
marked yet, so an unfinished day doesn't reset a live streak — and stops at the first gap.

**Alarms survive reboots.** From Android M onward a scheduled alarm doesn't repeat on its own, so
`AlarmReceiver` re-arms itself for +24h each time it fires. It also listens for `BOOT_COMPLETED`,
reloads every habit from Firestore and rebuilds the whole reminder schedule, so reminders aren't
silently lost when the phone restarts.

Scheduling a single reminder, including the "that time already passed today" case:

<p align="center">
  <img src="docs/reminder-flow.png" width="270" alt="scheduleHabitReminder control flow">
</p>

## Data

Firestore, one collection:

```
habits/{habitId}
  id              String            Firestore-generated document ID
  name            String
  description     String            optional
  color           Long              ARGB
  reminderTime    String            "HH:mm"
  createdDate     Timestamp
  completedDates  Array<String>     "yyyy-MM-dd"
```

Settings stay local in `SharedPreferences`: `notifications_enabled`, `default_reminder_time`,
`dark_mode_enabled`.

## Building it

**Requirements:** Android Studio, JDK 17+, and a device or emulator on **Android 7.0 (API 24)** or
newer.

`app/google-services.json` is deliberately not in this repository — it identifies a specific
Firebase project. To build, supply your own:

1. Create a project in the [Firebase console](https://console.firebase.google.com/)
2. Add an Android app with package name `com.tomersegal.habittracker`
3. Enable **Firestore Database**
4. Download the generated `google-services.json` into `app/`

On first launch the app requests notification permission, and **Alarms & Reminders** permission for
exact reminder scheduling.

## Tech

Java · Android SDK (min API 24) · Firebase Firestore · MVVM · LiveData · RecyclerView ·
AlarmManager · BroadcastReceiver · SharedPreferences · Material Design
