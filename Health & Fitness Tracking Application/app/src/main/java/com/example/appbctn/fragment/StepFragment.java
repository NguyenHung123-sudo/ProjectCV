package com.example.appbctn.fragment;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.appbctn.R;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.model.HeartRateLog;
import com.example.appbctn.model.StepLog;
import com.example.appbctn.model.User;
import com.example.appbctn.utils.AppExecutors;
import com.example.appbctn.utils.DateUtils;
import com.example.appbctn.utils.HealthConnectFetcher;

import java.util.List;
import java.util.Locale;

public class StepFragment extends Fragment {

    private TextView tvStepsToday, tvStepsGoal, tvStepPercent, tvStepsKm;
    private TextView tvAvgSteps7d;
    private TextView tvHeartRate;
    private Button btnSyncWatch;
    private LinearLayout llStepHistory;
    
    private AppDatabase db;
    private User currentUser;
    private Handler refreshHandler = new Handler(Looper.getMainLooper());
    private Runnable refreshRunnable;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_step, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvStepsToday  = view.findViewById(R.id.tv_steps_today);
        tvStepsGoal   = view.findViewById(R.id.tv_steps_goal);
        tvStepPercent = view.findViewById(R.id.tv_step_percent);
        tvStepsKm     = view.findViewById(R.id.tv_steps_km);
        tvAvgSteps7d  = view.findViewById(R.id.tv_avg_steps_7d);
        tvHeartRate   = view.findViewById(R.id.tv_heart_rate);
        btnSyncWatch  = view.findViewById(R.id.btn_sync_watch);
        llStepHistory = view.findViewById(R.id.ll_step_history);

        db = AppDatabase.getInstance(requireContext());

        btnSyncWatch.setOnClickListener(v -> syncWatchData());

        loadData();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
        refreshRunnable = new Runnable() {
            @Override
            public void run() {
                if (isAdded()) {
                    loadData();
                    refreshHandler.postDelayed(this, 5000); // 5 giây load lại
                }
            }
        };
        refreshHandler.postDelayed(refreshRunnable, 5000);
    }

    @Override
    public void onPause() {
        super.onPause();
        if (refreshRunnable != null) {
            refreshHandler.removeCallbacks(refreshRunnable);
        }
    }

    private void syncWatchData() {
        Toast.makeText(getContext(), "Đang lấy dữ liệu từ đồng hồ...", Toast.LENGTH_SHORT).show();
        btnSyncWatch.setEnabled(false);
        
        HealthConnectFetcher.syncDataToday(requireContext(), new HealthConnectFetcher.HealthSyncCallback() {
            @Override
            public void onSuccess(int steps, int avgHeartRate) {
                if (!isAdded()) return;
                btnSyncWatch.setEnabled(true);
                
                String today = DateUtils.today();
                AppExecutors.getInstance().diskIO().execute(() -> {
                    // Update Steps
                    StepLog stepLog = db.stepLogDao().getByDate(today);
                    if (stepLog != null) {
                        db.stepLogDao().updateSteps(today, steps);
                    } else {
                        StepLog newLog = new StepLog();
                        newLog.date = today;
                        newLog.steps = steps;
                        db.stepLogDao().insert(newLog);
                    }
                    
                    // Update Heart Rate
                    HeartRateLog hrLog = db.heartRateLogDao().getByDate(today);
                    if (hrLog != null) {
                        hrLog.avgHeartRate = avgHeartRate;
                        db.heartRateLogDao().insert(hrLog); // Replace
                    } else {
                        HeartRateLog newHr = new HeartRateLog();
                        newHr.date = today;
                        newHr.avgHeartRate = avgHeartRate;
                        db.heartRateLogDao().insert(newHr);
                    }
                    
                    if (isAdded() && getActivity() != null) {
                        requireActivity().runOnUiThread(() -> {
                            Toast.makeText(getContext(), "Đã đồng bộ " + steps + " bước và nhịp tim " + avgHeartRate + " bpm", Toast.LENGTH_LONG).show();
                            loadData();
                        });
                    }
                });
            }

            @Override
            public void onError(@NonNull String error) {
                if (!isAdded()) return;
                btnSyncWatch.setEnabled(true);
                Toast.makeText(getContext(), error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void loadData() {
        String today = DateUtils.today();
        String sevenAgo = DateUtils.daysAgo(6);

        AppExecutors.getInstance().diskIO().execute(() -> {
            currentUser       = db.userDao().getUser();
            StepLog todayLog  = db.stepLogDao().getByDate(today);
            int stepsToday    = (todayLog != null) ? todayLog.steps : 0;
            int avgSteps      = db.stepLogDao().getAvgStepsFrom(sevenAgo);
            List<StepLog> history = db.stepLogDao().getEntriesFrom(sevenAgo);
            
            HeartRateLog hrLog = db.heartRateLogDao().getByDate(today);
            int hr = (hrLog != null) ? hrLog.avgHeartRate : 0;

            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isAdded() && getActivity() != null) {
                    updateUI(stepsToday, avgSteps, history, hr);
                }
            });
        });
    }

    private void updateUI(int stepsToday, int avgSteps, List<StepLog> history, int hr) {
        int goal = (currentUser != null && currentUser.stepGoal > 0) ? currentUser.stepGoal : 10000;
        float heightM = (currentUser != null) ? currentUser.height / 100f : 1.7f;
        double strideM = heightM * 0.414;
        double km = (stepsToday * strideM) / 1000.0;
        float weight = (currentUser != null) ? currentUser.weight : 60f;
        int calBurned = Math.round(stepsToday * (weight * 0.0005f));

        int pct = goal > 0 ? Math.min(100, stepsToday * 100 / goal) : 0;

        tvStepsToday.setText(String.format(Locale.US, "%,d", stepsToday));
        tvStepsGoal.setText(String.format(Locale.US, "Mục tiêu: %,d bước", goal));
        tvStepPercent.setText(pct + "%");
        tvStepsKm.setText(String.format(Locale.US, "%.2f km  •  🔥 %d kcal", km, calBurned));
        
        if (hr > 0) {
            tvHeartRate.setText(hr + " bpm");
        } else {
            tvHeartRate.setText("-- bpm");
        }

        int color;
        if (pct >= 100)      color = 0xFF66BB6A;
        else if (pct >= 70)  color = 0xFF26C6DA;
        else if (pct >= 40)  color = 0xFFFFCA28;
        else                 color = 0xFFEF5350;
        tvStepsToday.setTextColor(color);
        tvStepPercent.setTextColor(color);

        tvAvgSteps7d.setText(String.format(Locale.US, "TB 7 ngày: %,d bước/ngày  (mục tiêu: %,d)", avgSteps, goal));
        int avgColor = avgSteps >= goal ? 0xFF66BB6A : avgSteps >= goal * 0.7 ? 0xFFFFCA28 : 0xFFEF5350;
        tvAvgSteps7d.setTextColor(avgColor);

        renderHistory(history, goal);
    }

    private void renderHistory(List<StepLog> logs, int goal) {
        llStepHistory.removeAllViews();
        for (StepLog log : logs) {
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 10, 0, 10);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);

            TextView tvDate = new TextView(getContext());
            tvDate.setText(DateUtils.shortDayLabel(log.date));
            tvDate.setTextColor(0xFF78909C);
            tvDate.setTextSize(12f);
            tvDate.setMinWidth(dpToPx(44));
            row.addView(tvDate);

            ProgressBar mini = new ProgressBar(getContext(), null, android.R.attr.progressBarStyleHorizontal);
            mini.setMax(goal);
            mini.setProgress(Math.min(log.steps, goal));
            int barColor = log.steps >= goal ? 0xFF66BB6A : log.steps >= goal * 0.7 ? 0xFF26C6DA : 0xFFFFCA28;
            mini.setProgressTintList(android.content.res.ColorStateList.valueOf(barColor));
            mini.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0x33FFFFFF));
            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(0, dpToPx(8), 1f);
            barParams.setMargins(dpToPx(8), 0, dpToPx(8), 0);
            mini.setLayoutParams(barParams);
            row.addView(mini);

            TextView tvSteps = new TextView(getContext());
            tvSteps.setText(String.format(Locale.US, "%,d", log.steps));
            tvSteps.setTextColor(barColor);
            tvSteps.setTextSize(13f);
            tvSteps.setTypeface(null, android.graphics.Typeface.BOLD);
            tvSteps.setMinWidth(dpToPx(60));
            tvSteps.setGravity(android.view.Gravity.END);
            row.addView(tvSteps);

            llStepHistory.addView(row);

            View div = new View(getContext());
            div.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 1));
            div.setBackgroundColor(0x1AFFFFFF);
            llStepHistory.addView(div);
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
