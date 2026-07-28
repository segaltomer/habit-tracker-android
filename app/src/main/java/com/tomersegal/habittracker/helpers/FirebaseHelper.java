package com.tomersegal.habittracker.helpers;

import android.util.Log;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.tomersegal.habittracker.models.Habit;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * FirebaseHelper - מחלקה לניהול כל הפעולות מול Firebase Firestore
 *
 * מחלקה זו מטפלת בשמירה, טעינה, עדכון ומחיקה של הרגלים בענן.
 *
 * שימוש:
 *   FirebaseHelper firebaseHelper = new FirebaseHelper();
 *   firebaseHelper.saveHabit(habit, successListener, failureListener);
 */
public class FirebaseHelper {

    private static final String TAG = "FirebaseHelper";
    private static final String COLLECTION_HABITS = "habits";

    // אובייקטים של Firebase
    private FirebaseFirestore db;
    private CollectionReference habitsRef;

    // פורמט תאריך
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    /**
     * Constructor - מאתחל את החיבור ל-Firebase
     */
    public FirebaseHelper() {
        db = FirebaseFirestore.getInstance();
        habitsRef = db.collection(COLLECTION_HABITS);
        Log.d(TAG, "FirebaseHelper initialized");
    }

    // ======== פעולות שמירה וטעינה ========

    /**
     * הוספת הרגל חדש ל-Firebase
     * @param habit ההרגל להוספה
     * @param onComplete פעולה שתתבצע כשהפעולה מסתיימת
     */
    public void addHabit(Habit habit, OnCompleteListener<DocumentReference> onComplete) {
        habitsRef.add(habit.toMap())
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // עדכון ה-ID של ההרגל עם ה-ID שנוצר ב-Firebase
                        String newId = task.getResult().getId();
                        habit.setId(newId);

                        // עדכון המסמך עם ה-ID
                        habitsRef.document(newId).update("id", newId);

                        Log.d(TAG, "Habit added successfully: " + habit.getName());
                    } else {
                        Log.e(TAG, "Error adding habit: " + habit.getName(), task.getException());
                    }
                    onComplete.onComplete(task);
                });
    }

    /**
     * שמירת הרגל חדש או עדכון קיים ב-Firebase
     * @param habit ההרגל לשמירה
     * @param onSuccess פעולה שתתבצע במקרה של הצלחה
     * @param onFailure פעולה שתתבצע במקרה של כישלון
     */
    public void saveHabit(Habit habit, OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        // אם אין ID - ניצור ID חדש
        if (habit.getId() == null || habit.getId().isEmpty()) {
            String newId = habitsRef.document().getId();
            habit.setId(newId);
            Log.d(TAG, "Generated new ID for habit: " + newId);
        }

        Log.d(TAG, "Saving habit with ID: " + habit.getId() + ", Name: " + habit.getName());

        // שמירה ב-Firebase - וודא שה-ID נשמר גם בתוך המסמך
        habitsRef.document(habit.getId())
                .set(habit.toMap())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Habit saved successfully: " + habit.getName() + " with ID: " + habit.getId());
                    if (onSuccess != null) {
                        onSuccess.onSuccess(aVoid);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving habit: " + habit.getName(), e);
                    if (onFailure != null) {
                        onFailure.onFailure(e);
                    }
                });
    }
    /**
     * טעינת כל ההרגלים מ-Firebase
     * @param onComplete פעולה שתתבצע עם הרשימה
     */
    public void loadAllHabits(OnCompleteListener<List<Habit>> onComplete) {
        habitsRef.get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        QuerySnapshot snapshot = task.getResult();
                        List<Habit> habits = new ArrayList<>();

                        if (snapshot != null) {
                            for (DocumentSnapshot doc : snapshot.getDocuments()) {
                                try {
                                    Habit habit = Habit.fromMap(doc.getData());
                                    habits.add(habit);
                                } catch (Exception e) {
                                    Log.e(TAG, "Error parsing habit: " + doc.getId(), e);
                                }
                            }
                        }

                        Log.d(TAG, "Loaded " + habits.size() + " habits");
                        onComplete.onComplete(Tasks.forResult(habits));
                    } else {
                        Log.e(TAG, "Error loading habits", task.getException());
                        onComplete.onComplete(Tasks.forException(task.getException()));
                    }
                });
    }

    /**
     * טעינת הרגל בודד לפי ID
     * @param habitId מזהה ההרגל
     * @param onSuccess פעולה שתתבצע עם ההרגל שנטען
     * @param onFailure פעולה במקרה של שגיאה
     */
    public void loadHabitById(String habitId, OnSuccessListener<Habit> onSuccess, OnFailureListener onFailure) {
        habitsRef.document(habitId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Habit habit = Habit.fromMap(documentSnapshot.getData());
                        Log.d(TAG, "Habit loaded: " + habit.getName());
                        if (onSuccess != null) {
                            onSuccess.onSuccess(habit);
                        }
                    } else {
                        Log.w(TAG, "Habit not found: " + habitId);
                        if (onFailure != null) {
                            onFailure.onFailure(new Exception("Habit not found"));
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading habit: " + habitId, e);
                    if (onFailure != null) {
                        onFailure.onFailure(e);
                    }
                });
    }

    /**
     * עדכון הרגל קיים (גרסת OnCompleteListener)
     * @param habit ההרגל המעודכן
     * @param onComplete פעולה שתתבצע כשהפעולה מסתיימת
     */
    public void updateHabit(Habit habit, OnCompleteListener<Void> onComplete) {
        if (habit.getId() == null || habit.getId().isEmpty()) {
            Log.e(TAG, "Cannot update habit without ID");
            Exception exception = new Exception("Habit ID is required for update");
            onComplete.onComplete(Tasks.forException(exception));
            return;
        }

        habitsRef.document(habit.getId())
                .set(habit.toMap())
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Habit updated: " + habit.getName());
                    } else {
                        Log.e(TAG, "Error updating habit: " + habit.getName(), task.getException());
                    }
                    onComplete.onComplete(task);
                });
    }

    /**
     * עדכון הרגל קיים (גרסה ישנה עם OnSuccessListener)
     * @param habit ההרגל המעודכן
     * @param onSuccess פעולה בהצלחה
     * @param onFailure פעולה בכישלון
     */
    public void updateHabit(Habit habit, OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        if (habit.getId() == null || habit.getId().isEmpty()) {
            Log.e(TAG, "Cannot update habit without ID");
            if (onFailure != null) {
                onFailure.onFailure(new Exception("Habit ID is required for update"));
            }
            return;
        }

        habitsRef.document(habit.getId())
                .update(habit.toMap())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Habit updated: " + habit.getName());
                    if (onSuccess != null) {
                        onSuccess.onSuccess(aVoid);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating habit: " + habit.getName(), e);
                    if (onFailure != null) {
                        onFailure.onFailure(e);
                    }
                });
    }

    /**
     * מחיקת הרגל
     * @param habitId מזהה ההרגל למחיקה
     * @param onSuccess פעולה בהצלחה
     * @param onFailure פעולה בכישלון
     */
    public void deleteHabit(String habitId, OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        habitsRef.document(habitId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Habit deleted: " + habitId);
                    if (onSuccess != null) {
                        onSuccess.onSuccess(aVoid);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting habit: " + habitId, e);
                    if (onFailure != null) {
                        onFailure.onFailure(e);
                    }
                });
    }

    /**
     * סימון הרגל כבוצע בתאריך מסוים
     * @param habitId מזהה ההרגל
     * @param date התאריך (פורמט "yyyy-MM-dd")
     * @param onSuccess פעולה בהצלחה
     * @param onFailure פעולה בכישלון
     */
    public void markHabitCompleted(String habitId, String date,
                                   OnSuccessListener<Void> onSuccess,
                                   OnFailureListener onFailure) {
        // קודם נטען את ההרגל
        loadHabitById(habitId,
                habit -> {
                    // נוסיף את התאריך לרשימה
                    habit.markCompleted(date);

                    // נעדכן ב-Firebase
                    updateHabit(habit, onSuccess, onFailure);
                },
                onFailure
        );
    }

    /**
     * ביטול סימון ביצוע של הרגל
     * @param habitId מזהה ההרגל
     * @param date התאריך להסרה
     * @param onSuccess פעולה בהצלחה
     * @param onFailure פעולה בכישלון
     */
    public void unmarkHabitCompleted(String habitId, String date,
                                     OnSuccessListener<Void> onSuccess,
                                     OnFailureListener onFailure) {
        loadHabitById(habitId,
                habit -> {
                    habit.unmarkCompleted(date);
                    updateHabit(habit, onSuccess, onFailure);
                },
                onFailure
        );
    }

    /**
     * מחיקת כל ההרגלים (שימוש זהיר!)
     * @param onSuccess פעולה בהצלחה
     * @param onFailure פעולה בכישלון
     */
    public void deleteAllHabits(OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        habitsRef.get()
                .addOnSuccessListener(querySnapshot -> {
                    // מחיקה של כל document
                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        doc.getReference().delete();
                    }
                    Log.d(TAG, "All habits deleted");
                    if (onSuccess != null) {
                        onSuccess.onSuccess(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting all habits", e);
                    if (onFailure != null) {
                        onFailure.onFailure(e);
                    }
                });
    }

    /**
     * קבלת התאריך של היום בפורמט המתאים
     * @return מחרוזת תאריך "yyyy-MM-dd"
     */
    public String getTodayDate() {
        return dateFormat.format(new Date());
    }
}