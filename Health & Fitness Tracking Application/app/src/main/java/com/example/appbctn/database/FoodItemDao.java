package com.example.appbctn.database;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.example.appbctn.model.FoodItem;
import java.util.List;

@Dao
public interface FoodItemDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertAll(List<FoodItem> foods);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insert(FoodItem food);

    @Query("SELECT * FROM food_items WHERE name LIKE '%' || :query || '%' ORDER BY name ASC")
    LiveData<List<FoodItem>> searchFoods(String query);

    @Query("SELECT * FROM food_items WHERE name LIKE '%' || :query || '%' ORDER BY name ASC")
    List<FoodItem> searchFoodsSync(String query);

    @Query("SELECT * FROM food_items WHERE barcode = :code LIMIT 1")
    FoodItem getFoodByBarcodeSync(String code);

    @Query("SELECT * FROM food_items ORDER BY name ASC")
    LiveData<List<FoodItem>> getAllFoods();

    @Query("SELECT * FROM food_items ORDER BY name ASC")
    List<FoodItem> getAllFoodsSync();

    @Query("SELECT * FROM food_items WHERE category = :cat ORDER BY name ASC")
    LiveData<List<FoodItem>> getFoodsByCategory(String cat);

    @Query("SELECT COUNT(*) FROM food_items")
    int getCount();

    @Query("SELECT * FROM food_items WHERE id = :foodId")
    FoodItem getFoodById(int foodId);

    // Gợi ý thực đơn: lọc theo calo còn lại và protein thấp
    @Query("SELECT * FROM food_items WHERE calories <= :maxCal ORDER BY protein DESC LIMIT 6")
    List<FoodItem> suggestHighProtein(float maxCal);

    // Gợi ý món ít tinh bột
    @Query("SELECT * FROM food_items WHERE calories <= :maxCal ORDER BY carbs ASC LIMIT 6")
    List<FoodItem> suggestLowCarb(float maxCal);

    // Gợi ý ăn nhẹ phù hợp
    @Query("SELECT * FROM food_items WHERE calories <= :maxCal ORDER BY RANDOM() LIMIT 6")
    List<FoodItem> suggestRandom(float maxCal);
}
