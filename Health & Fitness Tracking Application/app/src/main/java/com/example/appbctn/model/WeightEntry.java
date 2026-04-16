package com.example.appbctn.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "weight_entries")
public class WeightEntry {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String date;   // "yyyy-MM-dd"
    public float weight;  // kg
}
