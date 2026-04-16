package com.example.appbctn.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "medication_logs")
public class MedicationLog {
    @PrimaryKey(autoGenerate = true)
    public int id;
    
    public String name;
    public String dosage;
    public String time; // e.g. "08:00"
    public boolean taken;
    public String date; // e.g. "2026-03-31"
}
