package com.example.appbctn.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "food_items")
public class FoodItem {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String name;
    public String category; // "Cơm/Bún/Phở", "Thịt/Cá", "Rau củ", "Đồ uống", "Snack"
    public float calories;  // calo / 1 suất
    public float protein;   // g
    public float carbs;     // g
    public float fat;       // g
    public String servingUnit; // "bát", "cái", "ly", "g", "miếng"
    public float servingSize;  // g per 1 unit
    public String barcode;     // Mã vạch để tra cứu offline
}
