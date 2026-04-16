package com.example.appbctn.database;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.example.appbctn.model.ExerciseLog;
import java.util.List;

@Dao
public interface ExerciseLogDao {
    @Insert
    void insert(ExerciseLog log);

    @Delete
    void delete(ExerciseLog log);

    @Query("SELECT * FROM exercise_logs WHERE date = :date ORDER BY timeAdded DESC")
    LiveData<List<ExerciseLog>> getLogsByDate(String date);

    @Query("SELECT * FROM exercise_logs WHERE date = :date ORDER BY timeAdded DESC")
    List<ExerciseLog> getLogsByDateSync(String date);

    @Query("SELECT SUM(caloriesBurned) FROM exercise_logs WHERE date = :date")
    LiveData<Integer> getTotalBurnedByDate(String date);

    // COALESCE để tránh NPE khi không có bản ghi tập thể dục
    @Query("SELECT COALESCE(SUM(caloriesBurned), 0) FROM exercise_logs WHERE date = :date")
    int getTotalBurnedByDateSync(String date);

    @Query("SELECT date, COALESCE(SUM(caloriesBurned), 0) as caloriesBurned FROM exercise_logs " +
           "WHERE date >= :startDate GROUP BY date ORDER BY date ASC")
    List<DailyExerciseSummary> getDailyExercise(String startDate);

    @Query("SELECT COUNT(DISTINCT date) FROM exercise_logs WHERE date >= :startDate")
    int getExerciseDaysFrom(String startDate);

    class DailyExerciseSummary {
        public String date;
        public int caloriesBurned;
    }
}
