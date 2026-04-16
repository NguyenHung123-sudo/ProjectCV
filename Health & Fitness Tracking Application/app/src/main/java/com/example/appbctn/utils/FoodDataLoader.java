package com.example.appbctn.utils;

import android.content.Context;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.database.FoodItemDao;
import com.example.appbctn.model.FoodItem;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * Load dữ liệu thực phẩm từ assets/foods_vn.json vào Room DB lần đầu khởi động
 */
public class FoodDataLoader {

    public static void loadIfEmpty(Context context) {
        Executors.newSingleThreadExecutor().execute(() -> {
            FoodItemDao dao = AppDatabase.getInstance(context).foodItemDao();
            if (dao.getCount() == 0) {
                try {
                    InputStream is = context.getAssets().open("foods_vn.json");
                    InputStreamReader reader = new InputStreamReader(is);
                    Type listType = new TypeToken<List<FoodItem>>() {}.getType();
                    List<FoodItem> foods = new Gson().fromJson(reader, listType);
                    if (foods != null && !foods.isEmpty()) {
                        dao.insertAll(foods);
                    }
                    reader.close();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }
}
