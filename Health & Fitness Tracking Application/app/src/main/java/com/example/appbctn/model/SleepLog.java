package com.example.appbctn.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Lưu thông tin giấc ngủ theo ngày */
@Entity(tableName = "sleep_logs")
public class SleepLog {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String date;         // "yyyy-MM-dd" (ngày ngủ dậy)
    public String sleepTime;    // "HH:mm" giờ đi ngủ
    public String wakeTime;     // "HH:mm" giờ thức dậy
    public float durationHours; // số giờ ngủ (tính từ sleep→wake)
    public int quality;         // 1(Tệ) → 5(Tốt) — self-assess
}
