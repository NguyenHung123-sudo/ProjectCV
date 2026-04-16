package com.example.appbctn;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.model.FoodItem;
import com.example.appbctn.model.MealLog;
import com.example.appbctn.model.User;
import com.example.appbctn.utils.AppExecutors;
import com.example.appbctn.utils.DateUtils;
import com.example.appbctn.utils.MealPlanEngine;

import java.util.List;

public class MealPlanActivity extends AppCompatActivity {

    private Button btnGenerate, btnApply;
    private ProgressBar progressBar;
    private TextView tvStatus, tvEmpty;
    private LinearLayout llContainer, llApply;
    private AppDatabase db;
    private List<MealPlanEngine.DailyPlan> currentPlanList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_meal_plan);

        db = AppDatabase.getInstance(this);
        btnGenerate = findViewById(R.id.btn_generate_plan);
        btnApply = findViewById(R.id.btn_apply_plan);
        progressBar = findViewById(R.id.progress_bar_ai);
        tvStatus = findViewById(R.id.tv_ai_status);
        tvEmpty = findViewById(R.id.tv_plan_empty);
        llContainer = findViewById(R.id.ll_plan_container);
        llApply = findViewById(R.id.ll_apply_plan);

        btnGenerate.setOnClickListener(v -> generateAIPlan());
        btnApply.setOnClickListener(v -> savePlanToDatabase());
    }

    private void generateAIPlan() {
        btnGenerate.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        tvStatus.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);
        llContainer.removeAllViews();
        llApply.setVisibility(View.GONE);

        AppExecutors.getInstance().diskIO().execute(() -> {
            User user = db.userDao().getUser();
            List<FoodItem> database = db.foodItemDao().getAllFoodsSync();

            if (user == null || database.isEmpty()) {
                AppExecutors.getInstance().mainThread().execute(() -> {
                    Toast.makeText(this, "Chưa có thông tin sức khỏe hoặc DB món ăn rỗng!", Toast.LENGTH_SHORT).show();
                    resetUI();
                });
                return;
            }

            // Lấy 15 món hay ăn nhất từ Nhật Ký
            List<Integer> favIds = db.mealLogDao().getFavoriteFoodIdsSync();
            List<FoodItem> favorites = new java.util.ArrayList<>();
            if (favIds != null && !favIds.isEmpty()) {
                for (FoodItem item : database) {
                    if (favIds.contains(item.id)) {
                        favorites.add(item);
                    }
                }
            }

            // Fake 1s loading cho người dùng cảm giác xịn xò của AI calculation (Algorithm có thể hoàn tất trong 50ms)
            try { Thread.sleep(1200); } catch (InterruptedException ignored) {}

            currentPlanList = MealPlanEngine.generateWeeklyPlan(
                    user.targetCalories, user.targetProtein, user.targetCarbs, user.targetFat,
                    database, favorites, DateUtils.today());

            AppExecutors.getInstance().mainThread().execute(() -> {
                renderPlanUI();
                progressBar.setVisibility(View.GONE);
                tvStatus.setVisibility(View.GONE);
                btnGenerate.setEnabled(true);
            });
        });
    }

    private void renderPlanUI() {
        if (currentPlanList == null || currentPlanList.isEmpty()) {
            resetUI();
            return;
        }
        
        for (MealPlanEngine.DailyPlan dayPlan : currentPlanList) {
            // Card Ngày
            LinearLayout dayCard = new LinearLayout(this);
            dayCard.setOrientation(LinearLayout.VERTICAL);
            dayCard.setBackgroundResource(R.drawable.bg_card_rounded);
            
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 0, 0, 24);
            dayCard.setLayoutParams(params);
            int p = (int) (16 * getResources().getDisplayMetrics().density);
            dayCard.setPadding(p, p, p, p);

            // Tiêu đề: Ngày + Tổng Calo
            TextView tvTitle = new TextView(this);
            tvTitle.setText(DateUtils.toDisplayDate(dayPlan.date) + " | " + Math.round(dayPlan.totalCalories) + " kcal");
            tvTitle.setTextColor(0xFFFFFFFF);
            tvTitle.setTextSize(16f);
            tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            tvTitle.setPadding(0, 0, 0, 16);
            dayCard.addView(tvTitle);

            // Render từng bữa
            String[] mealsInVn = {"Sáng", "Trưa", "Tối", "Ăn vặt"};
            String[] mealTypes = {"breakfast", "lunch", "dinner", "snack"};

            for (int i = 0; i < 4; i++) {
                String type = mealTypes[i];
                MealPlanEngine.PlannedMeal meal = null;
                for (MealPlanEngine.PlannedMeal m : dayPlan.meals) {
                    if (m.mealType.equals(type)) { meal = m; break; }
                }
                if (meal != null && !meal.items.isEmpty()) {
                    TextView tvMealName = new TextView(this);
                    tvMealName.setText("🌅 " + mealsInVn[i] + " (" + Math.round(meal.totalCalories) + " kcal)");
                    tvMealName.setTextColor(0xFF26C6DA);
                    tvMealName.setTextSize(14f);
                    tvMealName.setPadding(0, 8, 0, 4);
                    dayCard.addView(tvMealName);

                    for (FoodItem item : meal.items) {
                        TextView tvItem = new TextView(this);
                        tvItem.setText("   • " + item.name + " (" + Math.round(item.calories) + "kcal)");
                        tvItem.setTextColor(0xFFB0BEC5);
                        tvItem.setTextSize(13f);
                        dayCard.addView(tvItem);
                    }
                }
            }

            llContainer.addView(dayCard);
        }

        // Hiện nút Apply
        llApply.setVisibility(View.VISIBLE);
    }

    private void savePlanToDatabase() {
        if (currentPlanList == null || currentPlanList.isEmpty()) return;
        btnApply.setEnabled(false);
        Toast.makeText(this, "Đang khởi tạo nhật ký 7 ngày...", Toast.LENGTH_SHORT).show();

        AppExecutors.getInstance().diskIO().execute(() -> {
            for (MealPlanEngine.DailyPlan day : currentPlanList) {
                for (MealPlanEngine.PlannedMeal pm : day.meals) {
                    for (FoodItem food : pm.items) {
                        MealLog log = new MealLog();
                        log.foodId = food.id;
                        log.foodName = food.name;
                        log.mealType = pm.mealType;
                        log.quantity = 1f;
                        log.totalCalories = food.calories;
                        log.totalProtein = food.protein;
                        log.totalCarbs = food.carbs;
                        log.totalFat = food.fat;
                        log.date = day.date;
                        log.timeAdded = DateUtils.currentTime();
                        db.mealLogDao().insert(log);
                    }
                }
            }
            AppExecutors.getInstance().mainThread().execute(() -> {
                Toast.makeText(this, "Đã ghim thực đơn 7 ngày vào Nhật Ký!", Toast.LENGTH_LONG).show();
                finish();
            });
        });
    }

    private void resetUI() {
        btnGenerate.setEnabled(true);
        progressBar.setVisibility(View.GONE);
        tvStatus.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.VISIBLE);
        llApply.setVisibility(View.GONE);
    }
}
