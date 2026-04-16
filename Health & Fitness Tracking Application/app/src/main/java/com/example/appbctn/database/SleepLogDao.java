package com.example.appbctn.database;

import androidx.room.*;
import com.example.appbctn.model.SleepLog;
import java.util.List;

@Dao
public interface SleepLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(SleepLog log);

    @Delete
    void delete(SleepLog log);

    @Query("SELECT * FROM sleep_logs WHERE date = :date LIMIT 1")
    SleepLog getByDate(String date);

    @Query("SELECT * FROM sleep_logs WHERE date >= :startDate ORDER BY date ASC")
    List<SleepLog> getEntriesFrom(String startDate);

    @Query("SELECT COALESCE(AVG(durationHours), 0) FROM sleep_logs WHERE date >= :startDate")
    float getAvgSleepFrom(String startDate);

    @Query("SELECT COALESCE(AVG(quality), 0) FROM sleep_logs WHERE date >= :startDate")
    float getAvgQualityFrom(String startDate);
}
