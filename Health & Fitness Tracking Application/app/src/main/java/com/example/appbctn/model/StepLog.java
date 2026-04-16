package com.example.appbctn.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Lưu số bước chân theo ngày */
@Entity(tableName = "step_logs")
public class StepLog {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String date;   // "yyyy-MM-dd"
    public int steps;     // tổng bước tích lũy trong ngày
}
