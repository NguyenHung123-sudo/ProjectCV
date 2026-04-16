package com.example.appbctn.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "exercise_logs")
public class ExerciseLog {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String exerciseName;   // "Đi bộ", "Chạy bộ", "Đạp xe"...
    public int durationMin;       // phút
    public int caloriesBurned;    // kcal
    public String date;           // "yyyy-MM-dd"
    public String timeAdded;      // "HH:mm"
    public String metCode;        // key để tính MET, ví dụ "walking", "running"
}
