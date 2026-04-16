package com.example.appbctn.utils;

import com.example.appbctn.model.User;
import java.util.ArrayList;
import java.util.List;

/**
 * Engine phân tích nguy cơ sức khỏe dựa trên rule-based logic.
 * Sử dụng dữ liệu tích lũy 7 ngày gần nhất + chỉ số cơ thể (BMI, TDEE...).
 */
public class DiseaseRiskEngine {

    // Mức độ nguy cơ
    public static final int LEVEL_LOW    = 0;
    public static final int LEVEL_MEDIUM = 1;
    public static final int LEVEL_HIGH   = 2;

    /** Một mục cảnh báo nguy cơ */
    public static class RiskItem {
        public final String icon;
        public final String title;
        public final String description;
        public final String advice;
        public final int level; // LEVEL_LOW / LEVEL_MEDIUM / LEVEL_HIGH

        public RiskItem(String icon, String title, String description, String advice, int level) {
            this.icon = icon;
            this.title = title;
            this.description = description;
            this.advice = advice;
            this.level = level;
        }

        /** Màu hiển thị theo mức nguy cơ */
        public int getColor() {
            switch (level) {
                case LEVEL_HIGH:   return 0xFFEF5350; // Đỏ
                case LEVEL_MEDIUM: return 0xFFFFCA28; // Vàng
                default:           return 0xFF66BB6A; // Xanh lá
            }
        }

        public String getLevelLabel() {
            switch (level) {
                case LEVEL_HIGH:   return "Nguy cơ cao";
                case LEVEL_MEDIUM: return "Cần chú ý";
                default:           return "Bình thường";
            }
        }
    }

    /** Kết quả phân tích tổng thể */
    public static class RiskReport {
        public final List<RiskItem> items;
        public final int overallScore; // 0-100 (100 = khỏe mạnh nhất)
        public final String overallEmoji;
        public final String overallMessage;

        public RiskReport(List<RiskItem> items) {
            this.items = items;
            int highCount   = 0;
            int mediumCount = 0;
            for (RiskItem item : items) {
                if (item.level == LEVEL_HIGH)   highCount++;
                if (item.level == LEVEL_MEDIUM) mediumCount++;
            }
            // Tính điểm sức khỏe tổng thể (trừ điểm theo nguy cơ)
            int score = 100 - (highCount * 20) - (mediumCount * 8);
            this.overallScore = Math.max(0, Math.min(100, score));

            if (overallScore >= 80) {
                this.overallEmoji = "🏆";
                this.overallMessage = "Sức khỏe tốt! Tiếp tục duy trì nhé.";
            } else if (overallScore >= 60) {
                this.overallEmoji = "✅";
                this.overallMessage = "Sức khỏe ổn, nhưng cần cải thiện một số điểm.";
            } else if (overallScore >= 40) {
                this.overallEmoji = "⚠️";
                this.overallMessage = "Có một số rủi ro sức khỏe đáng lo ngại.";
            } else {
                this.overallEmoji = "🚨";
                this.overallMessage = "Nhiều yếu tố nguy cơ! Hãy điều chỉnh lối sống ngay.";
            }
        }
    }

    /**
     * Phân tích toàn diện nguy cơ sức khỏe.
     *
     * @param user         Thông tin người dùng (BMI, mục tiêu calo, v.v.)
     * @param avgCal7d     Calo trung bình/ngày trong 7 ngày qua
     * @param avgWater7d   Nước trung bình/ngày trong 7 ngày qua (ml)
     * @param avgSleep7d   Số giờ ngủ trung bình/đêm trong 7 ngày qua
     * @param avgSleepQuality7d Chất lượng ngủ trung bình (1-5)
     * @param avgSteps7d   Số bước chân trung bình/ngày trong 7 ngày qua
     * @param totalExerciseDays Số ngày tập thể dục trong 7 ngày qua
     * @param avgHeartRate7d Nhịp tim tĩnh trung bình 7 ngày qua
     */
    public static RiskReport analyze(
            User user,
            float avgCal7d,
            float avgWater7d,
            float avgSleep7d,
            float avgSleepQuality7d,
            int avgSteps7d,
            int totalExerciseDays,
            int avgHeartRate7d) {

        List<RiskItem> risks = new ArrayList<>();

        float bmi = HealthCalculator.calculateBMI(user.weight, user.height);

        // ─── 1. PHÂN TÍCH BMI ────────────────────────────────────────────
        if (bmi >= 30f) {
            risks.add(new RiskItem(
                "🔴", "Béo phì độ II",
                String.format("BMI %.1f — Mức độ béo phì này gây ra tình trạng viêm mãn tính trong cơ thể và làm tế bào kháng Insulin. Đây là nguyên nhân trực tiếp dẫn đến tiểu đường type 2, cao huyết áp và xơ vữa động mạch.", bmi),
                "Giảm calo 300–500 kcal/ngày, tập cardio ≥30 phút/ngày, gặp bác sĩ dinh dưỡng.",
                LEVEL_HIGH));
        } else if (bmi >= 25f) {
            risks.add(new RiskItem(
                "🟠", "Béo phì độ I",
                String.format("BMI %.1f — Thừa cân đáng kể khiến các khớp phải chịu áp lực lớn và tăng gánh nặng cho tim để bơm máu đi khắp cơ thể. Tăng nguy cơ thoái hóa khớp và suy tim.", bmi),
                "Mục tiêu giảm 0.5–1 kg/tuần, ưu tiên rau xanh & protein nạc.",
                LEVEL_HIGH));
        } else if (bmi >= 23f) {
            risks.add(new RiskItem(
                "🟡", "Thừa cân nhẹ",
                String.format("BMI %.1f — Chỉ số này cho thấy cơ thể bắt đầu tích tụ mỡ thừa ở vùng bụng. Nếu không kiểm soát, mỡ nội tạng sẽ tăng nhanh gây rối loạn mỡ máu.", bmi),
                "Duy trì hoặc giảm nhẹ cân, tăng hoạt động thể chất.",
                LEVEL_MEDIUM));
        } else if (bmi < 18.5f) {
            risks.add(new RiskItem(
                "🔵", "Thiếu cân",
                String.format("BMI %.1f — Cơ thể không đủ năng lượng và dưỡng chất dự trữ. Điều này làm suy yếu hệ miễn dịch, dễ mắc các bệnh nhiễm trùng và loãng xương sớm.", bmi),
                "Tăng calo 300 kcal/ngày, tập gym để tăng cơ, ưu tiên protein & chất béo lành mạnh.",
                LEVEL_MEDIUM));
        } else {
            risks.add(new RiskItem(
                "🟢", "Cân nặng bình thường",
                String.format("BMI %.1f — Chỉ số BMI trong ngưỡng khỏe mạnh. Bạn có ít nguy cơ mắc các bệnh chuyển hóa do cân nặng gây ra.", bmi),
                "Duy trì lối sống hiện tại, kiểm tra cân nặng định kỳ.",
                LEVEL_LOW));
        }

        // ─── 2. PHÂN TÍCH DINH DƯỠNG (Calo) ────────────────────────────
        if (user.targetCalories > 0 && avgCal7d > 0) {
            float caloRatio = avgCal7d / user.targetCalories;
            if (caloRatio > 1.25f) {
                risks.add(new RiskItem(
                    "🍔", "Ăn vượt calo mãn tính",
                    String.format("Trung bình %.0f kcal/ngày (vượt %.0f%%). Việc dư thừa năng lượng kéo dài khiến gan bị quá tải khi chuyển hóa đường thành mỡ, dẫn đến gan nhiễm mỡ và tiểu đường.",
                            avgCal7d, (caloRatio - 1) * 100),
                    "Giảm khẩu phần, hạn chế đồ chiên rán & đồ ngọt, ăn chậm nhai kỹ.",
                    LEVEL_HIGH));
            } else if (caloRatio > 1.1f) {
                risks.add(new RiskItem(
                    "📈", "Calo hơi cao",
                    String.format("Trung bình %.0f kcal/ngày (cao hơn %.0f%%). Thói quen này làm tăng dần mỡ nội tạng bao quanh các cơ quan, gây áp lực lên hệ thống tiêu hóa và tim mạch.", avgCal7d, (caloRatio - 1) * 100),
                    "Chú ý khẩu phần bữa tối, thay đồ ăn vặt bằng trái cây.",
                    LEVEL_MEDIUM));
            } else if (caloRatio < 0.6f) {
                risks.add(new RiskItem(
                    "⚡", "Thiếu năng lượng nghiêm trọng",
                    String.format("Chỉ ăn %.0f kcal/ngày (thiếu %.0f%%). Cơ thể phải tự phân hủy cơ bắp để lấy năng lượng, gây mệt mỏi, rụng tóc và làm chậm hoàn toàn quá trình trao đổi chất.",
                            avgCal7d, (1 - caloRatio) * 100),
                    "Ăn đủ bữa, chia nhỏ 4–5 bữa/ngày, tham khảo thực đơn cân bằng.",
                    LEVEL_HIGH));
            } else if (caloRatio < 0.85f) {
                risks.add(new RiskItem(
                    "📉", "Ăn ít hơn mục tiêu",
                    String.format("Trung bình %.0f kcal/ngày (đạt %.0f%%). Việc ăn không đủ khiến cơ thể luôn trong trạng thái đói tâm lý, dễ dẫn đến ăn bù không kiểm soát vào hôm sau.", avgCal7d, caloRatio * 100),
                    "Thêm bữa ăn nhẹ lành mạnh giữa buổi (hạt, sữa chua, trái cây).",
                    LEVEL_MEDIUM));
            }
        }

        // ─── 3. PHÂN TÍCH UỐNG NƯỚC ─────────────────────────────────────
        if (user.targetWaterMl > 0) {
            float waterRatio = avgWater7d / user.targetWaterMl;
            if (waterRatio < 0.5f) {
                risks.add(new RiskItem(
                    "💧", "Mất nước mãn tính",
                    String.format("Chỉ uống %.0f ml/ngày (đạt %.0f%%). Thiếu nước khiến máu cô đặc, làm thận phải làm việc quá tải để lọc chất thải, tăng nguy cơ sỏi thận và táo bón nặng.",
                            avgWater7d, waterRatio * 100),
                    "Đặt nhắc uống nước mỗi 1–2 tiếng, luôn mang theo bình nước.",
                    LEVEL_HIGH));
            } else if (waterRatio < 0.75f) {
                risks.add(new RiskItem(
                    "🚰", "Uống không đủ nước",
                    String.format("Trung bình %.0f ml/ngày. Năng suất lọc của cơ thể giảm, dễ gây khô da, đau đầu và làm chậm quá trình đốt cháy mỡ thừa (lipolysis).", avgWater7d),
                    "Uống 1 ly nước ngay sau khi thức dậy và trước mỗi bữa ăn.",
                    LEVEL_MEDIUM));
            }
        }

        // ─── 4. PHÂN TÍCH GIẤC NGỦ ──────────────────────────────────────
        if (avgSleep7d > 0) {
            if (avgSleep7d < 5f) {
                risks.add(new RiskItem(
                    "😴", "Thiếu ngủ trầm trọng",
                    String.format("Ngủ trung bình %.1f giờ. Cơ thể không đủ thời gian để tái tạo hệ thống miễn dịch và đào thải độc tố khỏi não. Tăng nguy cơ béo phì do rối loạn hormone đói (Leptin/Ghrelin).",
                            avgSleep7d),
                    "Cố gắng ngủ lúc 22h–23h, không dùng điện thoại trước giờ ngủ 1 tiếng.",
                    LEVEL_HIGH));
            } else if (avgSleep7d < 6.5f) {
                risks.add(new RiskItem(
                    "🌙", "Ngủ chưa đủ giấc",
                    String.format("Ngủ trung bình %.1f giờ. Làm giảm khả năng tập trung, tăng hormone stress Cortisol gây cao huyết áp và dễ cáu gắt.", avgSleep7d),
                    "Duy trì giờ ngủ cố định, hạn chế caffeine sau 15h.",
                    LEVEL_MEDIUM));
            } else if (avgSleep7d > 9.5f) {
                risks.add(new RiskItem(
                    "😪", "Ngủ quá nhiều",
                    String.format("Ngủ trung bình %.1f giờ. Ngủ quá dài có thể làm rối loạn nhịp sinh học, tăng nguy cơ mắc bệnh tim mạch và làm cơ thể uể oải hơn.",
                            avgSleep7d),
                    "Tăng cường hoạt động thể chất ban ngày, kiểm tra sức khỏe tổng quát.",
                    LEVEL_MEDIUM));
            }

            // Chất lượng giấc ngủ
            if (avgSleepQuality7d > 0 && avgSleepQuality7d < 2.5f) {
                risks.add(new RiskItem(
                    "😖", "Chất lượng giấc ngủ kém",
                    String.format("Điểm chất lượng ngủ trung bình: %.1f/5. Có thể bị rối loạn giấc ngủ.", avgSleepQuality7d),
                    "Kiểm tra môi trường ngủ (nhiệt độ, tiếng ồn), thử thiền định hoặc đọc sách trước ngủ.",
                    LEVEL_MEDIUM));
            }
        }

        // ─── 5. PHÂN TÍCH VẬN ĐỘNG ──────────────────────────────────────
        if (totalExerciseDays == 0) {
            risks.add(new RiskItem(
                "🛋️", "Không vận động",
                "Cơ bắp toàn thân và hệ tim mạch không được kích hoạt trong 7 ngày. Việc thiếu vận động làm máu kém lưu thông, yếu khớp và là nguyên nhân số 1 gây tử vong sớm do bệnh tim.",
                "Bắt đầu với 15–20 phút đi bộ mỗi ngày, tăng dần lên 30 phút.",
                LEVEL_HIGH));
        } else if (totalExerciseDays <= 2) {
            risks.add(new RiskItem(
                "🏃", "Vận động chưa đủ",
                String.format("Chỉ tập %d/7 ngày. Với cường độ này, tim và phổi không đủ 'thử thách' để duy trì sức bền, dễ gây mệt mỏi khi phải làm việc nặng.", totalExerciseDays),
                "Cố gắng tập ít nhất 3–4 buổi/tuần, mỗi buổi 30–45 phút.",
                LEVEL_MEDIUM));
        }

        // Bước chân
        if (avgSteps7d > 0 && user.stepGoal > 0) {
            float stepRatio = (float) avgSteps7d / user.stepGoal;
            if (stepRatio < 0.4f) {
                risks.add(new RiskItem(
                    "👟", "Ít vận động (bước chân)",
                    String.format("Trung bình %,d bước/ngày, chỉ đạt %.0f%% mục tiêu %,d bước.",
                            avgSteps7d, stepRatio * 100, user.stepGoal),
                    "Đi bộ thay thang máy, đi bộ đến nơi làm việc, đứng dậy mỗi tiếng.",
                    LEVEL_MEDIUM));
            }
        }

        // ─── 6. PHÂN TÍCH NHỊP TIM ──────────────────────────────────────
        if (avgHeartRate7d > 0) {
            if (avgHeartRate7d > 100) {
                risks.add(new RiskItem(
                    "🫀", "Nhịp tim tĩnh quá cao",
                    String.format("Trung bình %d bpm. Nhịp tim tĩnh liên tục >100 nhịp/phút (Tachycardia) khiến cơ tim nhanh chóng suy yếu, báo hiệu hệ tim mạch đang làm việc quá mức hoặc stress nặng.", avgHeartRate7d),
                    "Nghỉ ngơi tức thời, tránh caffeine, theo dõi hoặc đi khám tim mạch.",
                    LEVEL_HIGH));
            } else if (avgHeartRate7d >= 85) {
                risks.add(new RiskItem(
                    "💓", "Nhịp tim tĩnh khá cao",
                    String.format("Trung bình %d bpm. Cơ thể thiếu thể lực hoặc thiếu ngủ dẫn đến nhịp tim tĩnh tăng, làm giảm hiệu suất bơm máu (cung lượng tim thấp).", avgHeartRate7d),
                    "Bắt đầu đi bộ và tập thể dục nhẹ nhàng để rèn luyện cơ tim.",
                    LEVEL_MEDIUM));
            } else if (avgHeartRate7d >= 50 && avgHeartRate7d <= 75) {
                risks.add(new RiskItem(
                    "❤️‍🔥", "Nhịp tim tĩnh vô cùng khỏe mạnh",
                    String.format("Trung bình %d bpm. Hệ tim mạch hoạt động như một cỗ máy hoàn hảo, sức tiêu thụ oxy cơ tim thấp, giúp bạn sống thọ hơn.", avgHeartRate7d),
                    "Tuyệt vời! Hãy tiếp tục duy trì vận động thể thao đều đặn.",
                    LEVEL_LOW));
            }
        }

        // ─── 7. NGUY CƠ TIM MẠCH TỔNG HỢP ─────────────────────────────
        int heartRiskScore = 0;
        if (bmi >= 25f)                  heartRiskScore++;
        if (user.activityLevel == 1)     heartRiskScore++;
        if (avgCal7d > user.targetCalories * 1.15f) heartRiskScore++;
        if (avgSleep7d > 0 && avgSleep7d < 6f)       heartRiskScore++;
        if (user.age >= 40)              heartRiskScore++;
        if (avgHeartRate7d >= 85)        heartRiskScore += 2; // Nhịp tim là yếu tố siêu quan trọng

        if (heartRiskScore >= 4) {
            risks.add(new RiskItem(
                "❤️", "Nguy cơ tim mạch cao",
                "Cơ thể đang chịu áp lực cộng hưởng từ 4-5 yếu tố: thừa cân, thiếu ngủ, ít vận động. Điều này làm dày thành động mạch, tăng mỡ máu và tạo gánh nặng cực lớn cho tim, dễ dẫn đến đột quỵ.",
                "Khám tim mạch định kỳ, đo huyết áp, xét nghiệm mỡ máu. Thay đổi lối sống ngay.",
                LEVEL_HIGH));
        } else if (heartRiskScore >= 2) {
            risks.add(new RiskItem(
                "💗", "Chú ý sức khỏe tim mạch",
                String.format("Có %d yếu tố nguy cơ (như BMI cao, ít tập luyện) đang tác động xấu đến hệ tuần hoàn. Nếu không điều chỉnh ngay, các chỉ số sẽ chuyển biến sang nguy cơ cao.", heartRiskScore),
                "Tăng cường vận động, giảm muối & chất béo bão hoà trong khẩu phần.",
                LEVEL_MEDIUM));
        }

        return new RiskReport(risks);
    }
}
