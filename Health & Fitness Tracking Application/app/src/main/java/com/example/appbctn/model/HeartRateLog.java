package com.example.appbctn.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "heart_rate_logs")
public class HeartRateLog {
    @PrimaryKey
    @NonNull
    public String date = ""; // Format YYYY-MM-DD
    
    public int avgHeartRate;
    public int maxHeartRate;
    public int minHeartRate;
}
