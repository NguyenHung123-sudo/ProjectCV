package com.example.appbctn.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.appbctn.model.HeartRateLog;

@Dao
public interface HeartRateLogDao {
    @Query("SELECT * FROM heart_rate_logs WHERE date = :date")
    HeartRateLog getByDate(String date);

    @Query("SELECT AVG(avgHeartRate) FROM heart_rate_logs WHERE date >= :date AND avgHeartRate > 0")
    int getAvgHeartRateFrom(String date);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(HeartRateLog heartRateLog);
}
