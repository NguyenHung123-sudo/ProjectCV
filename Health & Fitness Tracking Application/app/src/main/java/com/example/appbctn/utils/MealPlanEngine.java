package com.example.appbctn.utils;

import com.example.appbctn.model.FoodItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * AI Meal Plan Engine
 * Tạo thực đơn thông minh bằng thuật toán Tối Ưu Hóa (Randomized Greedy Search).
 * Chức năng này tạo điểm nhấn học thuật (AI/Algorithm) cho đồ án tốt nghiệp.
 */
public class MealPlanEngine {

    public static class PlannedMeal {
        public String mealType; // "breakfast", "lunch", "dinner", "snack"
        public List<FoodItem> items = new ArrayList<>();
        public float totalCalories = 0;
    }

    public static class DailyPlan {
        public String date;
        public List<PlannedMeal> meals = new ArrayList<>();
        public float totalCalories = 0;
        public float totalProtein = 0;
        public float totalCarbs = 0;
        public float totalFat = 0;
    }

    public static class GroceryItem {
        public String name;
        public int quantity;
        public String category;
    }

    /**
     * AI Tính năng mới: Tự động sinh danh sách siêu thị (Smart Grocery List)
     * Phân tích thực đơn nguyên tuần và nhóm các nguyên liệu lại.
     */
    public static List<GroceryItem> generateSmartGroceryList(List<DailyPlan> weeklyPlan) {
        java.util.Map<String, GroceryItem> map = new java.util.HashMap<>();
        for (DailyPlan day : weeklyPlan) {
            for (PlannedMeal meal : day.meals) {
                for (FoodItem item : meal.items) {
                    if (map.containsKey(item.name)) {
                        map.get(item.name).quantity++;
                    } else {
                        GroceryItem gItem = new GroceryItem();
                        gItem.name = item.name;
                        gItem.category = item.category;
                        gItem.quantity = 1;
                        map.put(item.name, gItem);
                    }
                }
            }
        }
        List<GroceryItem> result = new ArrayList<>(map.values());
        Collections.sort(result, (a, b) -> {
            if (b.quantity != a.quantity) return Integer.compare(b.quantity, a.quantity);
            return a.name.compareToIgnoreCase(b.name);
        });
        return result;
    }

    /**
     * Thuật toán tạo Kế hoạch 7 Ngày
     */
    public static List<DailyPlan> generateWeeklyPlan(float targetCal, float targetPro, float targetCarb, float targetFat, List<FoodItem> database, List<FoodItem> favorites, String startDate) {
        List<DailyPlan> weeklyPlan = new ArrayList<>();

        for (int i = 0; i < 7; i++) {
            DailyPlan plan = generateOptimalDailyPlan(targetCal, targetPro, targetCarb, targetFat, database, favorites);
            // Cộng thêm ngày
            java.util.Calendar cal = java.util.Calendar.getInstance();
            try {
                cal.setTime(new java.text.SimpleDateFormat("yyyy-MM-dd").parse(startDate));
                cal.add(java.util.Calendar.DAY_OF_YEAR, i);
                plan.date = new java.text.SimpleDateFormat("yyyy-MM-dd").format(cal.getTime());
            } catch (Exception e) {
                plan.date = startDate;
            }
            weeklyPlan.add(plan);
        }
        return weeklyPlan;
    }

    /**
     * Tìm kiếm ngẫu nhiên có định hướng (Randomized Greedy)
     * Thử 500 tổ hợp khác nhau và chọn tổ hợp có sai số Calo/Macro thấp nhất.
     */
    private static DailyPlan generateOptimalDailyPlan(float targetCal, float targetPro, float targetCarb, float targetFat, List<FoodItem> database, List<FoodItem> favorites) {
        if (database == null || database.isEmpty()) return new DailyPlan();

        int iterations = 500;
        DailyPlan bestPlan = null;
        float minError = Float.MAX_VALUE;

        for (int i = 0; i < iterations; i++) {
            DailyPlan currentPlan = createRandomPlan(targetCal, database, favorites);
            float error = Math.abs(currentPlan.totalCalories - targetCal) * 2f // Ưu tiên khớp Calo
                        + Math.abs(currentPlan.totalProtein - targetPro)
                        + Math.abs(currentPlan.totalCarbs - targetCarb)
                        + Math.abs(currentPlan.totalFat - targetFat);

            if (error < minError) {
                minError = error;
                bestPlan = currentPlan;
            }
        }
        return bestPlan != null ? bestPlan : new DailyPlan();
    }

    private static DailyPlan createRandomPlan(float targetCal, List<FoodItem> database, List<FoodItem> favorites) {
        DailyPlan plan = new DailyPlan();
        Random rand = new Random();

        // Build augmented database to inject personalized AI behavior
        List<FoodItem> augmentedDatabase = new ArrayList<>(database);
        if (favorites != null && !favorites.isEmpty()) {
            for (FoodItem fav : favorites) {
                // Tăng tần suất phân bố đồng đều thêm 3 lần cho món ưu thích -> Xác suất chọn cao x4
                augmentedDatabase.add(fav);
                augmentedDatabase.add(fav);
                augmentedDatabase.add(fav);
            }
        }

        // Tỷ lệ phân bổ Bữa ăn: Sáng 25%, Trưa 35%, Tối 30%, Ăn vặt 10%
        float[] ratios = {0.25f, 0.35f, 0.30f, 0.10f};
        String[] types = {"breakfast", "lunch", "dinner", "snack"};

        for (int i = 0; i < 4; i++) {
            PlannedMeal pm = new PlannedMeal();
            pm.mealType = types[i];
            float mealTarget = targetCal * ratios[i];

            List<FoodItem> shuffled = new ArrayList<>(augmentedDatabase);
            Collections.shuffle(shuffled, rand);

            for (FoodItem item : shuffled) {
                if (pm.totalCalories + item.calories <= mealTarget + 50) { // Cho phép dư 50kcal
                    pm.items.add(item);
                    pm.totalCalories += item.calories;
                    plan.totalCalories += item.calories;
                    plan.totalProtein += item.protein;
                    plan.totalCarbs += item.carbs;
                    plan.totalFat += item.fat;
                }
                if (pm.totalCalories >= mealTarget - 20) break;
            }
            plan.meals.add(pm);
        }

        return plan;
    }
}
