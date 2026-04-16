package com.example.appbctn.database;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.example.appbctn.model.MealLog;
import java.util.List;

@Dao
public interface MealLogDao {
    @Insert
    void insert(MealLog log);

    @Delete
    void delete(MealLog log);

    @Query("SELECT * FROM meal_logs WHERE date = :date ORDER BY mealType ASC")
    LiveData<List<MealLog>> getLogsByDate(String date);

    @Query("SELECT * FROM meal_logs WHERE date = :date ORDER BY mealType ASC")
    List<MealLog> getLogsByDateSync(String date);

    @Query("SELECT SUM(totalCalories) FROM meal_logs WHERE date = :date")
    LiveData<Float> getTotalCaloriesByDate(String date);

    // Dùng Float (nullable) để tránh NullPointerException khi không có bản ghi
    @Query("SELECT COALESCE(SUM(totalProtein), 0) FROM meal_logs WHERE date = :date")
    float getTotalProteinByDateSync(String date);

    @Query("SELECT COALESCE(SUM(totalCarbs), 0) FROM meal_logs WHERE date = :date")
    float getTotalCarbsByDateSync(String date);

    @Query("SELECT COALESCE(SUM(totalFat), 0) FROM meal_logs WHERE date = :date")
    float getTotalFatByDateSync(String date);

    @Query("SELECT COALESCE(SUM(totalCalories), 0) FROM meal_logs WHERE date = :date")
    float getTotalCaloriesByDateSync(String date);

    // Thống kê 7 ngày gần nhất (dùng cho biểu đồ)
    @Query("SELECT date, COALESCE(SUM(totalCalories), 0) as totalCalories FROM meal_logs " +
           "WHERE date >= :startDate GROUP BY date ORDER BY date ASC")
    List<DailyCalorieSummary> getDailyCalories(String startDate);

    @Query("SELECT COALESCE(AVG(daily_cal), 0) FROM (SELECT SUM(totalCalories) as daily_cal FROM meal_logs WHERE date >= :startDate GROUP BY date)")
    float getAvgCaloriesFrom(String startDate);

    // Lấy 15 món hay ăn nhất để làm gợi ý cho thực đơn AI
    @Query("SELECT foodId FROM meal_logs GROUP BY foodId ORDER BY COUNT(foodId) DESC LIMIT 15")
    List<Integer> getFavoriteFoodIdsSync();

    // Inner class cho query tổng hợp
    class DailyCalorieSummary {
        public String date;
        public float totalCalories;
    }
}
