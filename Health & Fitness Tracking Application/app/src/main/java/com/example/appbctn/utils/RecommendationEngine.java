package com.example.appbctn.utils;

import com.example.appbctn.database.FoodItemDao;
import com.example.appbctn.model.FoodItem;
import java.util.List;

/**
 * Thuật toán gợi ý thực đơn bữa tiếp theo dựa theo calo & macros còn lại
 */
public class RecommendationEngine {

    public static class RecommendationResult {
        public String message;
        public String emoji;
        public List<FoodItem> suggestions;

        public RecommendationResult(String emoji, String message, List<FoodItem> suggestions) {
            this.emoji = emoji;
            this.message = message;
            this.suggestions = suggestions;
        }
    }

    /**
     * @param remainingCal    Calo còn lại trong ngày
     * @param targetProtein   Mục tiêu protein (g)
     * @param currentProtein  Protein đã nạp (g)
     * @param targetCarbs     Mục tiêu carbs (g)
     * @param currentCarbs    Carbs đã nạp (g)
     * @param dao             FoodItemDao để truy vấn gợi ý
     */
    public static RecommendationResult recommend(
            float remainingCal,
            float targetProtein, float currentProtein,
            float targetCarbs, float currentCarbs,
            FoodItemDao dao) {

        // CASE 1: Đã vượt calo
        if (remainingCal <= 0) {
            return new RecommendationResult(
                    "⚠️",
                    "Bạn đã đạt hoặc vượt mục tiêu calo hôm nay!\nHãy đi bộ 30 phút để cân bằng nhé.",
                    null
            );
        }

        float proteinPercent = (targetProtein > 0) ? (currentProtein / targetProtein) * 100 : 100;
        float carbsPercent   = (targetCarbs > 0)   ? (currentCarbs / targetCarbs) * 100 : 100;

        // CASE 2: Thiếu protein (< 50% mục tiêu)
        if (proteinPercent < 50f) {
            List<FoodItem> foods = dao.suggestHighProtein(remainingCal);
            return new RecommendationResult(
                    "💪",
                    "Bạn đang thiếu đạm! Ưu tiên thực phẩm giàu protein nhé.",
                    foods
            );
        }

        // CASE 3: Quá nhiều tinh bột (> 120% mục tiêu)
        if (carbsPercent > 120f) {
            List<FoodItem> foods = dao.suggestLowCarb(remainingCal);
            return new RecommendationResult(
                    "🥗",
                    "Bạn đã nạp nhiều tinh bột hôm nay. Chọn món ít carb cho bữa tiếp theo!",
                    foods
            );
        }

        // CASE 4: Còn rất ít calo (< 200)
        if (remainingCal < 200f) {
            List<FoodItem> foods = dao.suggestRandom(remainingCal);
            return new RecommendationResult(
                    "🍎",
                    String.format("Chỉ còn %.0f calo, chọn đồ ăn nhẹ thôi nhé!", remainingCal),
                    foods
            );
        }

        // CASE 5: Bình thường - gợi ý ngẫu nhiên phù hợp
        List<FoodItem> foods = dao.suggestRandom(remainingCal);
        return new RecommendationResult(
                "✅",
                String.format("Còn %.0f calo cho hôm nay. Ăn uống cân bằng nhé!", remainingCal),
                foods
        );
    }
}
