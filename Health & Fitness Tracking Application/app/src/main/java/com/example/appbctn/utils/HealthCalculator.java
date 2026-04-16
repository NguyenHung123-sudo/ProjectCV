package com.example.appbctn.utils;

import com.example.appbctn.model.User;

/**
 * Tính toán các chỉ số sức khỏe theo công thức Mifflin-St Jeor
 */
public class HealthCalculator {

    /** Tính Basal Metabolic Rate (Calo tiêu thụ khi nghỉ ngơi hoàn toàn) */
    public static float calculateBMR(User user) {
        float bmr;
        if ("male".equals(user.gender)) {
            bmr = (10f * user.weight) + (6.25f * user.height) - (5f * user.age) + 5;
        } else {
            bmr = (10f * user.weight) + (6.25f * user.height) - (5f * user.age) - 161;
        }
        return bmr;
    }

    /** Tính Total Daily Energy Expenditure (Tổng calo cần thiết/ngày) */
    public static float calculateTDEE(User user) {
        float bmr = calculateBMR(user);
        float multiplier;
        switch (user.activityLevel) {
            case 1: multiplier = 1.2f;   break; // Ít vận động
            case 2: multiplier = 1.55f;  break; // Vừa phải (tập 3-5 ngày/tuần)
            case 3: multiplier = 1.725f; break; // Nhiều (tập hàng ngày)
            default: multiplier = 1.2f;
        }
        return bmr * multiplier;
    }

    /** Tính mục tiêu Calo/ngày dựa theo mục tiêu người dùng */
    public static int calculateTargetCalories(User user) {
        float tdee = calculateTDEE(user);
        switch (user.goal) {
            case "lose_0.5": return Math.round(tdee - 250);
            case "lose_1":   return Math.round(tdee - 500);
            case "gain":     return Math.round(tdee + 300);
            default:         return Math.round(tdee); // maintain
        }
    }

    /** Mục tiêu nước/ngày (ml) */
    public static int calculateTargetWater(User user) {
        return Math.round(user.weight * 35);
    }

    /** Mục tiêu Protein/ngày (g) - 1.6g per kg cân nặng */
    public static float calculateTargetProtein(User user) {
        return user.weight * 1.6f;
    }

    /** Mục tiêu Carbs/ngày (g) - 45% tổng calo, 4 calo/g */
    public static float calculateTargetCarbs(int targetCalories) {
        return (targetCalories * 0.45f) / 4f;
    }

    /** Mục tiêu Fat/ngày (g) - 25% tổng calo, 9 calo/g */
    public static float calculateTargetFat(int targetCalories) {
        return (targetCalories * 0.25f) / 9f;
    }

    /** Tính BMI */
    public static float calculateBMI(float weight, float height) {
        float heightM = height / 100f;
        return weight / (heightM * heightM);
    }

    /** Đánh giá tình trạng BMI */
    public static String getBMIStatus(float bmi) {
        if (bmi < 18.5f)      return "Thiếu cân";
        else if (bmi < 23f)    return "Bình thường";
        else if (bmi < 25f)    return "Thừa cân";
        else if (bmi < 30f)    return "Béo phì độ I";
        else                   return "Béo phì độ II";
    }

    /** Mô tả mức độ vận động */
    public static String getActivityLabel(int level) {
        switch (level) {
            case 1: return "Ít vận động";
            case 2: return "Vừa phải";
            case 3: return "Nhiều";
            default: return "Không xác định";
        }
    }

    /** Mô tả mục tiêu */
    public static String getGoalLabel(String goal) {
        switch (goal) {
            case "lose_0.5": return "Giảm 0.5 kg/tuần";
            case "lose_1":   return "Giảm 1 kg/tuần";
            case "maintain": return "Duy trì cân nặng";
            case "gain":     return "Tăng cân";
            default:         return goal;
        }
    }
}
