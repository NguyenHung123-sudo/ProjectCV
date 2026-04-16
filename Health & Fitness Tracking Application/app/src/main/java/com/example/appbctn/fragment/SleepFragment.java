package com.example.appbctn.fragment;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.appbctn.R;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.model.SleepLog;
import com.example.appbctn.utils.DateUtils;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

public class SleepFragment extends Fragment {

    private TextView tvSleepTime, tvWakeTime, tvSleepDuration;
    private TextView tvAvgSleep, tvQualityLabel;
    private ProgressBar progressSleep;
    private LinearLayout llSleepHistory;
    private Button btnSetSleepTime, btnSetWakeTime, btnSaveSleep;
    private RatingBar ratingQuality;
    private AppDatabase db;

    private String sleepTime = "22:00";
    private String wakeTime  = "06:00";
    private final float TARGET_SLEEP_HOURS = 8f;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_sleep, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvSleepTime    = view.findViewById(R.id.tv_sleep_time);
        tvWakeTime     = view.findViewById(R.id.tv_wake_time);
        tvSleepDuration = view.findViewById(R.id.tv_sleep_duration);
        tvAvgSleep     = view.findViewById(R.id.tv_avg_sleep_7d);
        tvQualityLabel = view.findViewById(R.id.tv_quality_label);
        progressSleep  = view.findViewById(R.id.progress_sleep);
        llSleepHistory = view.findViewById(R.id.ll_sleep_history);
        btnSetSleepTime = view.findViewById(R.id.btn_set_sleep_time);
        btnSetWakeTime  = view.findViewById(R.id.btn_set_wake_time);
        btnSaveSleep    = view.findViewById(R.id.btn_save_sleep);
        ratingQuality   = view.findViewById(R.id.rating_sleep_quality);

        db = AppDatabase.getInstance(requireContext());

        updateDurationPreview();

        btnSetSleepTime.setOnClickListener(v -> showTimePicker(true));
        btnSetWakeTime.setOnClickListener(v -> showTimePicker(false));
        ratingQuality.setOnRatingBarChangeListener((rb, rating, fromUser) ->
                updateQualityLabel(rating));
        btnSaveSleep.setOnClickListener(v -> saveSleepLog());

        loadHistory();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadHistory();
    }

    private void showTimePicker(boolean isSleepTime) {
        String[] parts = (isSleepTime ? sleepTime : wakeTime).split(":");
        int hour = Integer.parseInt(parts[0]);
        int min  = Integer.parseInt(parts[1]);

        new TimePickerDialog(requireContext(), (tp, h, m) -> {
            String time = String.format(Locale.US, "%02d:%02d", h, m);
            if (isSleepTime) {
                sleepTime = time;
                tvSleepTime.setText("Giờ ngủ: " + time);
            } else {
                wakeTime = time;
                tvWakeTime.setText("Thức dậy: " + time);
            }
            updateDurationPreview();
        }, hour, min, true).show();
    }

    private void updateDurationPreview() {
        tvSleepTime.setText("Giờ ngủ: " + sleepTime);
        tvWakeTime.setText("Thức dậy: " + wakeTime);

        float hours = calcHours(sleepTime, wakeTime);
        tvSleepDuration.setText(String.format(Locale.US, "Thời gian ngủ: %.1f giờ", hours));

        int pct = Math.min(100, Math.round(hours / TARGET_SLEEP_HOURS * 100));
        progressSleep.setMax(100);
        progressSleep.setProgress(pct);

        int color;
        if (hours >= 7.5f)      color = 0xFF66BB6A;
        else if (hours >= 6f)   color = 0xFFFFCA28;
        else                    color = 0xFFEF5350;
        tvSleepDuration.setTextColor(color);
    }

    private void updateQualityLabel(float rating) {
        String[] labels = {"", "Rất tệ 😩", "Tệ 😞", "Bình thường 😐", "Tốt 😊", "Rất tốt 😴✨"};
        int idx = Math.min(5, Math.max(1, Math.round(rating)));
        tvQualityLabel.setText(labels[idx]);
    }

    private void saveSleepLog() {
        float hours   = calcHours(sleepTime, wakeTime);
        int quality   = Math.round(ratingQuality.getRating());
        if (quality == 0) quality = 3; // Default: bình thường

        SleepLog log = new SleepLog();
        log.date          = DateUtils.today();
        log.sleepTime     = sleepTime;
        log.wakeTime      = wakeTime;
        log.durationHours = hours;
        log.quality       = quality;

        final SleepLog finalLog = log;
        Executors.newSingleThreadExecutor().execute(() -> {
            db.sleepLogDao().insert(finalLog); // REPLACE nếu đã có bản ghi ngày hôm nay
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                Toast.makeText(getContext(),
                        String.format(Locale.US, "✅ Đã lưu giấc ngủ: %.1f giờ", hours),
                        Toast.LENGTH_SHORT).show();
                loadHistory();
            });
        });
    }

    private void loadHistory() {
        String sevenDaysAgo = DateUtils.daysAgo(6);
        Executors.newSingleThreadExecutor().execute(() -> {
            List<SleepLog> logs   = db.sleepLogDao().getEntriesFrom(sevenDaysAgo);
            float avgSleep        = db.sleepLogDao().getAvgSleepFrom(sevenDaysAgo);

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                if (!isAdded()) return;
                renderHistory(logs, avgSleep);
            });
        });
    }

    private void renderHistory(List<SleepLog> logs, float avgSleep) {
        tvAvgSleep.setText(String.format(Locale.US, "TB 7 ngày: %.1f giờ / đêm  (mục tiêu: %.0f giờ)",
                avgSleep, TARGET_SLEEP_HOURS));

        int avgColor;
        if (avgSleep >= 7.5f)     avgColor = 0xFF66BB6A;
        else if (avgSleep >= 6f)  avgColor = 0xFFFFCA28;
        else                      avgColor = 0xFFEF5350;
        tvAvgSleep.setTextColor(avgColor);

        llSleepHistory.removeAllViews();
        for (SleepLog log : logs) {
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 12, 0, 12);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);

            // Ngày
            TextView tvDate = new TextView(getContext());
            tvDate.setText(DateUtils.shortDayLabel(log.date));
            tvDate.setTextColor(0xFF78909C);
            tvDate.setTextSize(12f);
            tvDate.setMinWidth(dpToPx(40));
            row.addView(tvDate);

            // Thời gian ngủ
            TextView tvInfo = new TextView(getContext());
            tvInfo.setText(String.format(Locale.US, "  %s → %s  (%.1f giờ)",
                    log.sleepTime, log.wakeTime, log.durationHours));
            tvInfo.setTextColor(0xFFCFD8DC);
            tvInfo.setTextSize(13f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            tvInfo.setLayoutParams(lp);
            row.addView(tvInfo);

            // Rating sao
            String stars = log.quality >= 4 ? "⭐⭐⭐⭐" : log.quality >= 3 ? "⭐⭐⭐" : log.quality >= 2 ? "⭐⭐" : "⭐";
            TextView tvStar = new TextView(getContext());
            tvStar.setText(stars);
            tvStar.setTextSize(12f);
            row.addView(tvStar);

            llSleepHistory.addView(row);

            // Divider
            View div = new View(getContext());
            div.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
            div.setBackgroundColor(0x1AFFFFFF);
            llSleepHistory.addView(div);
        }
    }

    /** Tính số giờ ngủ từ sleepTime đến wakeTime (qua nửa đêm nếu cần) */
    private float calcHours(String sleep, String wake) {
        try {
            String[] sp = sleep.split(":"), wp = wake.split(":");
            int sleepMins = Integer.parseInt(sp[0]) * 60 + Integer.parseInt(sp[1]);
            int wakeMins  = Integer.parseInt(wp[0]) * 60 + Integer.parseInt(wp[1]);
            int diff = wakeMins - sleepMins;
            if (diff <= 0) diff += 24 * 60; // qua nửa đêm
            return diff / 60f;
        } catch (Exception e) { return 0f; }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
