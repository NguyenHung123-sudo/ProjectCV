package com.example.appbctn.database;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.example.appbctn.model.WaterLog;
import java.util.List;

@Dao
public interface WaterLogDao {
    @Insert
    void insert(WaterLog log);

    @Delete
    void delete(WaterLog log);

    @Query("SELECT * FROM water_logs WHERE date = :date ORDER BY time ASC")
    LiveData<List<WaterLog>> getLogsByDate(String date);

    @Query("SELECT * FROM water_logs WHERE date = :date ORDER BY time ASC")
    List<WaterLog> getLogsByDateSync(String date);

    @Query("SELECT SUM(amountMl) FROM water_logs WHERE date = :date")
    LiveData<Integer> getTotalWaterByDate(String date);

    // COALESCE để tránh NPE khi unbox null -> int
    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_logs WHERE date = :date")
    int getTotalWaterByDateSync(String date);

    @Query("SELECT date, COALESCE(SUM(amountMl), 0) as amountMl FROM water_logs " +
           "WHERE date >= :startDate GROUP BY date ORDER BY date ASC")
    List<DailyWaterSummary> getDailyWater(String startDate);

    @Query("SELECT COALESCE(AVG(daily_water), 0) FROM (SELECT SUM(amountMl) as daily_water FROM water_logs WHERE date >= :startDate GROUP BY date)")
    float getAvgWaterFrom(String startDate);

    class DailyWaterSummary {
        public String date;
        public int amountMl;
    }
}
