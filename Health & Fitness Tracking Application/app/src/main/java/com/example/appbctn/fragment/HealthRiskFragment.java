package com.example.appbctn.fragment;

import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.appbctn.R;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.model.User;
import com.example.appbctn.utils.DateUtils;
import com.example.appbctn.utils.DiseaseRiskEngine;
import com.example.appbctn.utils.AppExecutors;
import java.util.concurrent.Executor;

public class HealthRiskFragment extends Fragment {

    private TextView tvOverallEmoji, tvOverallScore, tvOverallMsg;
    private LinearLayout llRiskItems;
    private ProgressBar progressOverall;
    private TextView tvLastUpdated;
    private Button btnRefresh;
    private AppDatabase db;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_health_risk, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvOverallEmoji  = view.findViewById(R.id.tv_risk_overall_emoji);
        tvOverallScore  = view.findViewById(R.id.tv_risk_overall_score);
        tvOverallMsg    = view.findViewById(R.id.tv_risk_overall_msg);
        progressOverall = view.findViewById(R.id.progress_health_score);
        llRiskItems     = view.findViewById(R.id.ll_risk_items);
        tvLastUpdated   = view.findViewById(R.id.tv_risk_last_updated);
        btnRefresh      = view.findViewById(R.id.btn_risk_refresh);

        db = AppDatabase.getInstance(requireContext());
        
        // Bật animation cho container
        llRiskItems.setLayoutTransition(new android.animation.LayoutTransition());

        btnRefresh.setOnClickListener(v -> loadRiskData());
        loadRiskData();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadRiskData();
    }

    private void loadRiskData() {
        if (btnRefresh != null) {
            btnRefresh.setEnabled(false);
            btnRefresh.setText("⌛ Đang tính...");
        }

        String sevenDaysAgo = DateUtils.daysAgo(6);

        AppExecutors.getInstance().diskIO().execute(() -> {
            User user = db.userDao().getUser();
            if (user == null || !isAdded()) {
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (btnRefresh != null) btnRefresh.setEnabled(true);
                });
                return;
            }

            // Lấy dữ liệu 7 ngày qua
            float avgCal7d     = db.mealLogDao().getAvgCaloriesFrom(sevenDaysAgo);
            float avgWater7d   = db.waterLogDao().getAvgWaterFrom(sevenDaysAgo);
            float avgSleep7d   = db.sleepLogDao().getAvgSleepFrom(sevenDaysAgo);
            float avgSleepQuality = db.sleepLogDao().getAvgQualityFrom(sevenDaysAgo);
            int avgSteps7d     = db.stepLogDao().getAvgStepsFrom(sevenDaysAgo);
            int exerciseDays   = db.exerciseLogDao().getExerciseDaysFrom(sevenDaysAgo);
            int avgHeartRate7d = db.heartRateLogDao().getAvgHeartRateFrom(sevenDaysAgo);

            DiseaseRiskEngine.RiskReport report = DiseaseRiskEngine.analyze(
                    user, avgCal7d, avgWater7d, avgSleep7d, avgSleepQuality, avgSteps7d, exerciseDays, avgHeartRate7d);

            if (!isAdded()) return;
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isAdded() && getActivity() != null) {
                    renderReport(report);
                    if (btnRefresh != null) {
                        btnRefresh.setEnabled(true);
                        btnRefresh.setText("🔄 Phân tích");
                    }
                }
            });
        });
    }

    private void renderReport(DiseaseRiskEngine.RiskReport report) {
        // Header tổng quan
        tvOverallEmoji.setText(report.overallEmoji);
        tvOverallScore.setText(report.overallScore + " / 100");
        tvOverallMsg.setText(report.overallMessage);
        progressOverall.setMax(100);
        progressOverall.setProgress(report.overallScore);

        // Màu progress theo điểm
        int scoreColor;
        if (report.overallScore >= 80)      scoreColor = 0xFF66BB6A;
        else if (report.overallScore >= 60) scoreColor = 0xFF26C6DA;
        else if (report.overallScore >= 40) scoreColor = 0xFFFFCA28;
        else                                scoreColor = 0xFFEF5350;
        tvOverallScore.setTextColor(scoreColor);

        tvLastUpdated.setText("Cập nhật: " + DateUtils.toDisplayDate(DateUtils.today()));

        // Phân loại và thông báo tóm tắt
        int high = 0, med = 0;
        for (DiseaseRiskEngine.RiskItem item : report.items) {
            if (item.level == DiseaseRiskEngine.LEVEL_HIGH) high++;
            else if (item.level == DiseaseRiskEngine.LEVEL_MEDIUM) med++;
        }
        
        if (high > 0) {
            Toast.makeText(getContext(), "⚠️ Phát hiện " + high + " nguy cơ sức khỏe mức độ cao!", Toast.LENGTH_LONG).show();
        } else if (med > 0) {
            Toast.makeText(getContext(), "🔍 Có " + med + " vấn đề cần chú ý cải thiện.", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(getContext(), "✨ Chỉ số sức khỏe của bạn đang rất tốt!", Toast.LENGTH_SHORT).show();
        }

        // Sắp xếp: Nguy cơ cao lên đầu
        java.util.Collections.sort(report.items, (a, b) -> Integer.compare(b.level, a.level));

        // Render từng mục nguy cơ
        llRiskItems.removeAllViews();
        for (DiseaseRiskEngine.RiskItem item : report.items) {
            addRiskCard(item);
        }
    }

    private void addRiskCard(DiseaseRiskEngine.RiskItem item) {
        // Card container
        LinearLayout card = new LinearLayout(getContext());
        card.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.setMargins(0, 0, 0, dpToPx(12));
        card.setLayoutParams(cardParams);
        card.setPadding(dpToPx(16), dpToPx(14), dpToPx(16), dpToPx(14));
        card.setBackgroundResource(R.drawable.bg_card_dark);

        // Dòng header: icon + title + badge mức nguy cơ
        LinearLayout headerRow = new LinearLayout(getContext());
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // Emoji icon
        TextView tvIcon = new TextView(getContext());
        tvIcon.setText(item.icon + "  ");
        tvIcon.setTextSize(22f);
        headerRow.addView(tvIcon);

        // Title
        TextView tvTitle = new TextView(getContext());
        tvTitle.setText(item.title);
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setTextColor(0xFFECEFF1);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tvTitle.setLayoutParams(titleParams);
        headerRow.addView(tvTitle);

        // Badge mức nguy cơ
        TextView tvBadge = new TextView(getContext());
        tvBadge.setText(item.getLevelLabel());
        tvBadge.setTextSize(11f);
        tvBadge.setTypeface(null, android.graphics.Typeface.BOLD);
        tvBadge.setTextColor(item.getColor());
        tvBadge.setPadding(dpToPx(8), dpToPx(3), dpToPx(8), dpToPx(3));
        headerRow.addView(tvBadge);

        card.addView(headerRow);

        // Separator
        View sep = new View(getContext());
        LinearLayout.LayoutParams sepParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 1);
        sepParams.setMargins(0, dpToPx(8), 0, dpToPx(8));
        sep.setLayoutParams(sepParams);
        sep.setBackgroundColor(0x22FFFFFF);
        card.addView(sep);

        // Mô tả
        TextView tvDesc = new TextView(getContext());
        tvDesc.setText(item.description);
        tvDesc.setTextSize(13f);
        tvDesc.setTextColor(0xFFB0BEC5);
        tvDesc.setLineSpacing(4f, 1f);
        card.addView(tvDesc);

        // Lời khuyên
        LinearLayout adviceRow = new LinearLayout(getContext());
        adviceRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams advParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        advParams.setMargins(0, dpToPx(8), 0, 0);
        adviceRow.setLayoutParams(advParams);
        adviceRow.setPadding(dpToPx(10), dpToPx(8), dpToPx(10), dpToPx(8));
        adviceRow.setBackgroundColor(0x11FFFFFF);

        TextView tvAdvice = new TextView(getContext());
        tvAdvice.setText("💡 " + item.advice);
        tvAdvice.setTextSize(12f);
        tvAdvice.setTextColor(0xFFCFD8DC);
        tvAdvice.setLineSpacing(3f, 1f);
        adviceRow.addView(tvAdvice);
        card.addView(adviceRow);

        llRiskItems.addView(card);
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}
