package com.example.appbctn.utils;

import com.example.appbctn.model.User;
import java.util.ArrayList;
import java.util.List;

/**
 * Engine dự đoán bệnh cụ thể nếu người dùng tiếp tục xu hướng hiện tại.
 * Mỗi bệnh trả về xác suất % + lý do + cảnh báo + lời khuyên.
 */
public class DiseasePredictor {

    public static final int LEVEL_SAFE     = 0;
    public static final int LEVEL_WATCH    = 1; // Cần theo dõi
    public static final int LEVEL_MODERATE = 2; // Nguy cơ trung bình
    public static final int LEVEL_HIGH     = 3; // Nguy cơ cao
    public static final int LEVEL_CRITICAL = 4; // Cần gặp bác sĩ

    // ─── Model ──────────────────────────────────────────────────────────────

    public static class DiseaseRisk {
        public final String id;
        public final String icon;
        public final String name;
        public final String nameVi;
        public final int probability;        // 0–95 %
        public final int level;
        public final String cause;           // Nguyên nhân từ dữ liệu hiện tại
        public final String trend;           // "Nếu tiếp tục X tuần nữa..."
        public final String[] symptoms;      // Triệu chứng cần lưu ý
        public final String whenToSeeDoctor; // Khi nào cần gặp bác sĩ
        public final String immediateAction; // Hành động ngay lập tức

        DiseaseRisk(String id, String icon, String name, String nameVi,
                    int probability, int level, String cause, String trend,
                    String[] symptoms, String whenToSeeDoctor, String immediateAction) {
            this.id              = id;
            this.icon            = icon;
            this.name            = name;
            this.nameVi          = nameVi;
            this.probability     = Math.min(95, Math.max(0, probability));
            this.level           = level;
            this.cause           = cause;
            this.trend           = trend;
            this.symptoms        = symptoms;
            this.whenToSeeDoctor = whenToSeeDoctor;
            this.immediateAction = immediateAction;
        }

        public int getColor() {
            switch (level) {
                case LEVEL_CRITICAL: return 0xFFB71C1C;
                case LEVEL_HIGH:     return 0xFFEF5350;
                case LEVEL_MODERATE: return 0xFFFFCA28;
                case LEVEL_WATCH:    return 0xFF26C6DA;
                default:             return 0xFF66BB6A;
            }
        }

        public String getLevelLabel() {
            switch (level) {
                case LEVEL_CRITICAL: return "Nguy hiểm";
                case LEVEL_HIGH:     return "Nguy cơ cao";
                case LEVEL_MODERATE: return "Cần chú ý";
                case LEVEL_WATCH:    return "Theo dõi";
                default:             return "An toàn";
            }
        }
    }

    public static class PredictionReport {
        public final List<DiseaseRisk> diseases;   // Chỉ diseases có xác suất > 0
        public final int healthScore;              // 0–100
        public final String topWarning;            // Cảnh báo quan trọng nhất
        public final int criticalCount;
        public final int highCount;

        PredictionReport(List<DiseaseRisk> all) {
            diseases = new ArrayList<>();
            int c = 0, h = 0;
            for (DiseaseRisk d : all) {
                if (d.probability > 5) diseases.add(d); // Chỉ hiển thị có nguy cơ thực
                if (d.level == LEVEL_CRITICAL) c++;
                if (d.level == LEVEL_HIGH)     h++;
            }
            criticalCount = c;
            highCount     = h;

            // Tính điểm sức khỏe
            int deduct = 0;
            for (DiseaseRisk d : diseases) {
                if (d.level == LEVEL_CRITICAL) deduct += 25;
                else if (d.level == LEVEL_HIGH)     deduct += 15;
                else if (d.level == LEVEL_MODERATE) deduct += 7;
                else if (d.level == LEVEL_WATCH)    deduct += 3;
            }
            healthScore = Math.max(0, 100 - deduct);

            // Cảnh báo quan trọng nhất
            DiseaseRisk top = null;
            for (DiseaseRisk d : diseases) {
                if (top == null || d.level > top.level ||
                        (d.level == top.level && d.probability > top.probability)) {
                    top = d;
                }
            }
            topWarning = (top != null && top.level >= LEVEL_MODERATE)
                    ? top.icon + " " + top.nameVi + " — " + top.probability + "% nguy cơ"
                    : null;
        }
    }

    // ─── Main Analysis ───────────────────────────────────────────────────────

    /**
     * @param user           Thông tin người dùng
     * @param avgCal7d       Calo TB 7 ngày qua
     * @param avgWater7d     Nước TB 7 ngày qua (ml)
     * @param avgSleep7d     Giờ ngủ TB 7 ngày qua
     * @param avgSleepQual   Chất lượng ngủ TB (1–5)
     * @param avgSteps7d     Bước chân TB 7 ngày qua
     * @param exerciseDays7  Số ngày tập thể dục trong 7 ngày
     */
    public static PredictionReport predict(
            User user,
            float avgCal7d,
            float avgWater7d,
            float avgSleep7d,
            float avgSleepQual,
            int   avgSteps7d,
            int   exerciseDays7) {

        float bmi = HealthCalculator.calculateBMI(user.weight, user.height);
        float calRatio   = user.targetCalories > 0 ? avgCal7d / user.targetCalories : 1f;
        float waterRatio = user.targetWaterMl  > 0 ? avgWater7d / user.targetWaterMl : 1f;
        float stepRatio  = user.stepGoal       > 0 ? (float) avgSteps7d / user.stepGoal : 1f;
        boolean female   = "female".equals(user.gender);

        List<DiseaseRisk> results = new ArrayList<>();

        // ── 1. Tiểu đường type 2 ─────────────────────────────────────────
        {
            int prob = 5;
            if (bmi >= 30f)           prob += 30;
            else if (bmi >= 27f)      prob += 20;
            else if (bmi >= 25f)      prob += 10;
            if (calRatio > 1.2f)      prob += 15;
            else if (calRatio > 1.1f) prob +=  7;
            if (exerciseDays7 == 0)   prob += 12;
            else if (exerciseDays7 <= 2) prob += 5;
            if (user.age >= 45)       prob += 10;
            else if (user.age >= 35)  prob +=  5;
            if (avgSleep7d > 0 && avgSleep7d < 6f) prob += 8;
            if (waterRatio >= 0.9f)   prob -= 5;

            int level = levelOf(prob, 20, 40, 60);
            String cause = buildCause(bmi, calRatio, exerciseDays7, avgSleep7d);
            results.add(new DiseaseRisk("diabetes_t2", "🩺", "Type 2 Diabetes", "Tiểu đường type 2",
                    prob, level,
                    cause,
                    "Nếu tiếp tục như vậy trong 6–12 tháng, đường huyết có thể tăng vĩnh viễn.",
                    new String[]{"Khát nước thường xuyên", "Đi tiểu nhiều", "Mệt mỏi không rõ lý do",
                            "Vết thương lành chậm", "Mờ mắt"},
                    "Đường huyết lúc đói > 6.1 mmol/L; xuất hiện ≥2 triệu chứng trên",
                    "Giảm 300–500 kcal/ngày; đi bộ 30 phút mỗi ngày; hạn chế đường & tinh bột trắng."));
        }

        // ── 2. Cao huyết áp ─────────────────────────────────────────────
        {
            int prob = 5;
            if (bmi >= 30f)             prob += 25;
            else if (bmi >= 27f)        prob += 15;
            else if (bmi >= 25f)        prob +=  8;
            if (exerciseDays7 == 0)     prob += 15;
            else if (exerciseDays7 <=2) prob +=  7;
            if (avgSleep7d > 0 && avgSleep7d < 6f) prob += 12;
            if (calRatio > 1.15f)       prob +=  8;
            if (user.age >= 50)         prob += 12;
            else if (user.age >= 40)    prob +=  6;
            if (waterRatio >= 0.85f)    prob -=  5;

            int level = levelOf(prob, 15, 35, 55);
            results.add(new DiseaseRisk("hypertension", "💔", "Hypertension", "Cao huyết áp",
                    prob, level,
                    buildCause(bmi, calRatio, exerciseDays7, avgSleep7d),
                    "Huyết áp có thể tăng dần theo từng tháng nếu không điều chỉnh lối sống.",
                    new String[]{"Đau đầu sau gáy buổi sáng", "Chóng mặt", "Mắt đỏ hoặc mờ",
                            "Ù tai", "Hồi hộp không lý do"},
                    "Huyết áp đo ≥ 140/90 mmHg trên 2 lần đo khác nhau",
                    "Giảm muối (< 5g/ngày); tập cardio nhẹ 30 phút/ngày; ngủ đủ 7–8 giờ."));
        }

        // ── 3. Bệnh tim mạch (tổng hợp) ────────────────────────────────
        {
            int prob = 3;
            if (bmi >= 30f)            prob += 20;
            else if (bmi >= 25f)       prob += 10;
            if (exerciseDays7 == 0)    prob += 18;
            else if (exerciseDays7 <=2)prob +=  8;
            if (calRatio > 1.2f)       prob += 12;
            if (avgSleep7d > 0 && avgSleep7d < 5.5f) prob += 15;
            else if (avgSleep7d > 0 && avgSleep7d < 6.5f) prob += 8;
            if (stepRatio < 0.4f)      prob += 10;
            if (user.age >= 50)        prob += 15;
            else if (user.age >= 40)   prob +=  8;
            if (!female)               prob +=  5; // Nam có nguy cơ cao hơn

            int level = levelOf(prob, 18, 38, 60);
            results.add(new DiseaseRisk("heart_disease", "❤️", "Heart Disease", "Bệnh tim mạch",
                    prob, level,
                    buildCause(bmi, calRatio, exerciseDays7, avgSleep7d),
                    "Nguy cơ tắc nghẽn mạch vành, nhồi máu cơ tim tích lũy theo tháng.",
                    new String[]{"Đau thắt ngực", "Khó thở khi gắng sức", "Tim đập nhanh bất thường",
                            "Phù chân", "Mệt mỏi kéo dài"},
                    "Đau ngực dữ dội, khó thở đột ngột, tê cánh tay trái → gọi cấp cứu ngay",
                    "Cardio 30 phút × 5 ngày/tuần; ăn nhiều rau xanh, cá; tránh chất béo bão hòa."));
        }

        // ── 4. Sỏi thận ──────────────────────────────────────────────────
        {
            int prob = 3;
            if (waterRatio < 0.5f)       prob += 35;
            else if (waterRatio < 0.65f) prob += 20;
            else if (waterRatio < 0.8f)  prob += 10;
            if (calRatio > 1.2f)         prob +=  8; // Ăn nhiều muối/đạm động vật
            if (bmi >= 28f)              prob +=  8;
            if (user.age >= 40)          prob +=  5;

            int level = levelOf(prob, 10, 25, 45);
            results.add(new DiseaseRisk("kidney_stones", "🪨", "Kidney Stones", "Sỏi thận",
                    prob, level,
                    String.format("Lượng nước trung bình chỉ %.0f ml/ngày (%.0f%% mục tiêu).",
                            avgWater7d, waterRatio * 100),
                    "Nước tiểu cô đặc kéo dài gây kết tinh khoáng chất trong thận.",
                    new String[]{"Đau lưng dữ dội một bên", "Nước tiểu vàng sậm hoặc có máu",
                            "Tiểu buốt, tiểu khó", "Buồn nôn, ói"},
                    "Đau lưng dữ dội + tiểu ra máu → đến cơ sở y tế ngay",
                    "Uống đủ " + user.targetWaterMl + " ml nước mỗi ngày; hạn chế muối và thịt đỏ."));
        }

        // ── 5. Gan nhiễm mỡ (NAFLD) ─────────────────────────────────────
        {
            int prob = 4;
            if (calRatio > 1.25f)       prob += 25;
            else if (calRatio > 1.1f)   prob += 12;
            if (bmi >= 30f)             prob += 20;
            else if (bmi >= 25f)        prob += 10;
            if (exerciseDays7 == 0)     prob += 10;
            if (user.age >= 40)         prob +=  5;

            int level = levelOf(prob, 15, 30, 50);
            results.add(new DiseaseRisk("nafld", "🫀", "Fatty Liver (NAFLD)", "Gan nhiễm mỡ",
                    prob, level,
                    String.format("Calo vượt %.0f%% mục tiêu + BMI %.1f.", (calRatio - 1) * 100, bmi),
                    "Mỡ tích tụ trong gan, nếu kéo dài có thể tiến triển thành xơ gan.",
                    new String[]{"Mệt mỏi không rõ, đau tức vùng gan (dưới sườn phải)",
                            "Chướng bụng", "Vàng da nhẹ (giai đoạn muộn)"},
                    "Xét nghiệm men gan (AST, ALT) tăng hoặc siêu âm bụng",
                    "Giảm đường, giảm chất béo trans; tập thể dục aerobic 3–5 ngày/tuần."));
        }

        // ── 6. Nguy cơ trầm cảm ────────────────────────────────────────
        {
            int prob = 3;
            if (avgSleep7d > 0 && avgSleep7d < 5f)  prob += 30;
            else if (avgSleep7d > 0 && avgSleep7d < 6f) prob += 18;
            if (avgSleepQual > 0 && avgSleepQual < 2.5f) prob += 15;
            if (exerciseDays7 == 0)   prob += 12;
            if (stepRatio < 0.3f)     prob +=  8;
            if (user.age >= 25 && user.age <= 45) prob += 5; // Nhóm tuổi rủi ro
            if (female)               prob +=  5;

            int level = levelOf(prob, 12, 28, 50);
            results.add(new DiseaseRisk("depression", "🧠", "Depression Risk", "Nguy cơ trầm cảm",
                    prob, level,
                    buildSleepCause(avgSleep7d, avgSleepQual, exerciseDays7),
                    "Thiếu ngủ kéo dài làm giảm serotonin và dopamine — nền tảng của trầm cảm.",
                    new String[]{"Buồn bã kéo dài > 2 tuần", "Mất hứng thú hoạt động yêu thích",
                            "Khó tập trung", "Thay đổi cảm giác thèm ăn", "Đau đầu mãn tính"},
                    "Cảm giác tuyệt vọng kéo dài, có ý định tự làm hại → gặp chuyên gia tâm lý",
                    "Ngủ đúng giờ (22h–23h); đi bộ ngoài trời 20 phút mỗi sáng; kết nối xã hội."));
        }

        // ── 7. Suy dinh dưỡng ──────────────────────────────────────────
        {
            int prob = 2;
            if (calRatio < 0.6f)       prob += 30;
            else if (calRatio < 0.75f) prob += 18;
            else if (calRatio < 0.85f) prob +=  8;
            if (bmi < 18.5f)           prob += 20;
            else if (bmi < 20f)        prob += 10;
            if (user.age <= 25)        prob +=  5; // Thanh niên năng lượng cao

            int level = levelOf(prob, 12, 28, 50);
            if (calRatio >= 0.9f)      level = LEVEL_SAFE; // Không lo nếu ăn đủ
            results.add(new DiseaseRisk("malnutrition", "⚡", "Malnutrition", "Suy dinh dưỡng",
                    calRatio >= 0.9f ? 0 : prob, level,
                    String.format("Trung bình chỉ ăn %.0f kcal/ngày (%.0f%% mục tiêu %d kcal).",
                            avgCal7d, calRatio * 100, user.targetCalories),
                    "Thiếu năng lượng kéo dài dẫn đến mất cơ, suy giảm miễn dịch, mệt mỏi mãn tính.",
                    new String[]{"Mệt mỏi cả ngày", "Rụng tóc", "Móng tay giòn, gãy",
                            "Thường xuyên bệnh vặt", "Khó tập trung"},
                    "BMI dưới 17 hoặc sụt cân nhanh không chủ đích > 10% trong 3 tháng",
                    "Chia 5–6 bữa nhỏ/ngày; ưu tiên protein + chất béo lành mạnh + carbs phức."));
        }

        // ── 8. Loãng xương ─────────────────────────────────────────────
        {
            boolean highRisk = female && user.age >= 40;
            int prob = highRisk ? 10 : 3;
            if (exerciseDays7 == 0)      prob += (highRisk ? 15 : 8);
            if (calRatio < 0.75f)        prob += 12;
            if (user.age >= 50)          prob += 15;
            if (bmi < 19f)               prob += 10;

            int level = levelOf(prob, 15, 30, 50);
            if (!highRisk && user.age < 35) level = Math.min(level, LEVEL_WATCH);
            results.add(new DiseaseRisk("osteoporosis", "🦴", "Osteoporosis", "Loãng xương",
                    prob, level,
                    "Ít vận động chịu trọng tải" + (female ? " + giới tính nữ" : "") +
                    (user.age >= 40 ? " + độ tuổi ≥40" : "") + ".",
                    "Mật độ xương giảm dần mỗi năm nếu không tập thể dục và bổ sung canxi.",
                    new String[]{"Đau lưng mãn tính", "Dễ gãy xương khi va chạm nhẹ",
                            "Chiều cao giảm dần", "Còng lưng"},
                    "Gãy xương cột sống hoặc hông; X-quang mật độ xương thấp",
                    "Tập tạ nhẹ hoặc yoga 3×/tuần; bổ sung Canxi + Vitamin D; phơi nắng sáng 15 phút."));
        }

        // ── 9. Béo phì tiến triển ────────────────────────────────────
        {
            int prob = 0;
            if (bmi >= 30f && calRatio > 1.05f) {
                prob = 40 + Math.round((calRatio - 1) * 100);
            } else if (bmi >= 25f && calRatio > 1.1f) {
                prob = 20 + Math.round((calRatio - 1) * 80);
            } else if (bmi >= 23f && calRatio > 1.15f) {
                prob = 10;
            }
            if (exerciseDays7 == 0) prob += 10;

            int level = levelOf(prob, 15, 35, 55);
            results.add(new DiseaseRisk("obesity_prog", "⚖️", "Obesity Progression", "Béo phì tiến triển",
                    prob, level,
                    String.format("BMI %.1f + ăn vượt %.0f%% mục tiêu = tăng cân dần.", bmi, (calRatio - 1) * 100),
                    String.format("Ước tính tăng %.1f kg/tháng nếu không thay đổi.", (avgCal7d - user.targetCalories) * 30 / 7700f),
                    new String[]{"Cân nặng tăng dần mỗi tuần", "Khó thở khi leo cầu thang",
                            "Đau khớp gối, hông", "Ngủ ngáy nặng"},
                    "BMI ≥ 30 hoặc vòng bụng nam > 90cm, nữ > 80cm",
                    "Giảm " + Math.round((avgCal7d - user.targetCalories)) + " kcal/ngày; " +
                    "thêm 30 phút đi bộ hàng ngày; theo dõi cân nặng hàng tuần."));
        }

        // ── 10. Đột quỵ ─────────────────────────────────────────────
        {
            int prob = 2;
            if (bmi >= 28f)             prob += 10;
            if (exerciseDays7 == 0)     prob += 10;
            if (avgSleep7d > 0 && avgSleep7d < 6f) prob += 12;
            if (calRatio > 1.2f)        prob +=  8;
            if (user.age >= 50)         prob += 20;
            else if (user.age >= 45)    prob += 12;
            else if (user.age >= 40)    prob +=  5;
            if (!female)                prob +=  5;

            int level = levelOf(prob, 15, 30, 50);
            results.add(new DiseaseRisk("stroke_risk", "🧨", "Stroke Risk", "Nguy cơ đột quỵ",
                    prob, level,
                    buildCause(bmi, calRatio, exerciseDays7, avgSleep7d),
                    "Các yếu tố nguy cơ tích lũy từng ngày — đột quỵ không cảnh báo trước.",
                    new String[]{"Đột ngột tê liệt một bên mặt/tay/chân", "Nói khó hoặc lú lẫn",
                            "Mất thị lực đột ngột", "Đau đầu dữ dội bất thường"},
                    "BẤT KỲ triệu chứng trên → GỌI CẤP CỨU NGAY (không chờ đợi)",
                    "Kiểm soát huyết áp; ngừng hút thuốc; tập thể dục đều đặn; ăn ít muối."));
        }

        return new PredictionReport(results);
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private static int levelOf(int prob, int watchAt, int modAt, int highAt) {
        if (prob <= 5)       return LEVEL_SAFE;
        if (prob < watchAt)  return LEVEL_WATCH;
        if (prob < modAt)    return LEVEL_MODERATE;
        if (prob < highAt)   return LEVEL_HIGH;
        return LEVEL_CRITICAL;
    }

    private static String buildCause(float bmi, float calRatio, int exDays, float sleep) {
        StringBuilder sb = new StringBuilder();
        if (bmi >= 25f)       sb.append(String.format("BMI %.1f (thừa cân); ", bmi));
        if (calRatio > 1.1f)  sb.append(String.format("ăn vượt %.0f%%; ", (calRatio - 1) * 100));
        if (exDays == 0)      sb.append("không tập thể dục; ");
        else if (exDays <= 2) sb.append("tập ít (").append(exDays).append("/7 ngày); ");
        if (sleep > 0 && sleep < 6.5f)
                              sb.append(String.format("ngủ %.1f giờ/đêm.", sleep));
        return sb.length() > 0 ? sb.toString().trim() : "Nhiều yếu tố nguy cơ kết hợp.";
    }

    private static String buildSleepCause(float sleep, float quality, int exDays) {
        StringBuilder sb = new StringBuilder();
        if (sleep > 0 && sleep < 7f)
            sb.append(String.format("Ngủ %.1f giờ/đêm (thiếu %.1f giờ); ", sleep, 8 - sleep));
        if (quality > 0 && quality < 3f)
            sb.append(String.format("chất lượng ngủ %.1f/5; ", quality));
        if (exDays == 0) sb.append("không vận động.");
        return sb.length() > 0 ? sb.toString() : "Chất lượng giấc ngủ và lối sống.";
    }
}
