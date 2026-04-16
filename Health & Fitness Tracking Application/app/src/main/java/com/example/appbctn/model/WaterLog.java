package com.example.appbctn.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "water_logs")
public class WaterLog {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int amountMl; // ml
    public String date;  // "yyyy-MM-dd"
    public String time;  // "HH:mm"
}
