package com.example.appbctn.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

@Entity(tableName = "meal_logs",
        foreignKeys = @ForeignKey(
                entity = FoodItem.class,
                parentColumns = "id",
                childColumns = "foodId",
                onDelete = ForeignKey.CASCADE))
public class MealLog {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int foodId;
    public String foodName;     // lưu thêm để hiển thị dễ dàng
    public String mealType;     // "breakfast","lunch","dinner","snack"
    public float quantity;      // số lượng suất
    public float totalCalories;
    public float totalProtein;
    public float totalCarbs;
    public float totalFat;
    public String date;         // "yyyy-MM-dd"
    public String timeAdded;    // "HH:mm"
}
