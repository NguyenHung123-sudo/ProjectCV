package com.example.appbctn.database;

import androidx.room.*;
import com.example.appbctn.model.StepLog;
import java.util.List;

@Dao
public interface StepLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(StepLog log);

    @Query("UPDATE step_logs SET steps = :steps WHERE date = :date")
    void updateSteps(String date, int steps);

    @Query("SELECT * FROM step_logs WHERE date = :date LIMIT 1")
    StepLog getByDate(String date);

    @Query("SELECT COALESCE(steps, 0) FROM step_logs WHERE date = :date")
    int getStepsByDate(String date);

    @Query("SELECT * FROM step_logs WHERE date >= :startDate ORDER BY date ASC")
    List<StepLog> getEntriesFrom(String startDate);

    @Query("SELECT COALESCE(SUM(steps), 0) FROM step_logs WHERE date >= :startDate")
    int getTotalStepsFrom(String startDate);

    @Query("SELECT COALESCE(AVG(steps), 0) FROM step_logs WHERE date >= :startDate")
    int getAvgStepsFrom(String startDate);
}
