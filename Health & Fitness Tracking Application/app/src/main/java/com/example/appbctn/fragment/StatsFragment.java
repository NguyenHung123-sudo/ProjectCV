package com.example.appbctn.fragment;

import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.appbctn.R;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.database.MealLogDao;
import com.example.appbctn.database.WaterLogDao;
import com.example.appbctn.database.ExerciseLogDao;
import com.example.appbctn.model.User;
import com.example.appbctn.model.WeightEntry;
import com.example.appbctn.utils.DateUtils;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.*;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.example.appbctn.utils.AppExecutors;
import com.example.appbctn.utils.CustomMarkerView;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import java.util.List;

public class StatsFragment extends Fragment {

    private BarChart chartCalories, chartWater;
    private LineChart chartWeight;
    private TextView tvAvgCal, tvAvgWater, tvTotalExercise;
    private RadioGroup rgPeriod;
    private Button btnAddWeight;
    private AppDatabase db;
    private int days = 7;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stats, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        chartCalories  = view.findViewById(R.id.chart_calories);
        chartWater     = view.findViewById(R.id.chart_water);
        chartWeight    = view.findViewById(R.id.chart_weight);
        tvAvgCal       = view.findViewById(R.id.tv_avg_cal);
        tvAvgWater     = view.findViewById(R.id.tv_avg_water);
        tvTotalExercise = view.findViewById(R.id.tv_total_exercise);
        rgPeriod       = view.findViewById(R.id.rg_period);
        btnAddWeight   = view.findViewById(R.id.btn_add_weight);

        db = AppDatabase.getInstance(requireContext());
        
        btnAddWeight.setOnClickListener(v -> showWeightDialog());

        setupChartStyle(chartCalories);
        setupChartStyle(chartWater);
        setupLineChartStyle(chartWeight);

        rgPeriod.setOnCheckedChangeListener((group, id) -> {
            if (id == R.id.rb_7days)  days = 7;
            else if (id == R.id.rb_14days) days = 14;
            else if (id == R.id.rb_30days) days = 30;
            loadData();
        });

        loadData();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        String startDate = DateUtils.daysAgo(days - 1);
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<MealLogDao.DailyCalorieSummary> calData = db.mealLogDao().getDailyCalories(startDate);
            List<WaterLogDao.DailyWaterSummary> waterData = db.waterLogDao().getDailyWater(startDate);
            List<ExerciseLogDao.DailyExerciseSummary> exData = db.exerciseLogDao().getDailyExercise(startDate);
            List<WeightEntry> weightData = db.weightEntryDao().getEntriesFrom(startDate);
            User user = db.userDao().getUser();

            if (!isAdded()) return;
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isAdded() && getActivity() != null) {
                    updateCalorieChart(calData);
                    updateWaterChart(waterData);
                    updateWeightChart(weightData);
                    updateSummary(calData, waterData, exData, user);
                }
            });
        });
    }

    private void updateCalorieChart(List<MealLogDao.DailyCalorieSummary> data) {
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < data.size(); i++) {
            entries.add(new BarEntry(i, data.get(i).totalCalories));
            labels.add(DateUtils.shortDayLabel(data.get(i).date));
        }
        if (entries.isEmpty()) { chartCalories.clear(); chartCalories.invalidate(); return; }

        BarDataSet set = new BarDataSet(entries, "Calo (kcal)");
        set.setColor(0xFFF97316); // Orange primary
        set.setDrawValues(false); // Clean UI

        chartCalories.setData(new BarData(set));
        chartCalories.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        
        CustomMarkerView mv = new CustomMarkerView(getContext(), R.layout.custom_marker_view, "kcal");
        mv.setChartView(chartCalories);
        chartCalories.setMarker(mv);

        chartCalories.getData().notifyDataChanged();
        chartCalories.notifyDataSetChanged();
        chartCalories.animateY(800);
        chartCalories.invalidate();
    }

    private void updateWaterChart(List<WaterLogDao.DailyWaterSummary> data) {
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < data.size(); i++) {
            entries.add(new BarEntry(i, data.get(i).amountMl));
            labels.add(DateUtils.shortDayLabel(data.get(i).date));
        }
        if (entries.isEmpty()) { chartWater.clear(); chartWater.invalidate(); return; }

        BarDataSet set = new BarDataSet(entries, "Nước (ml)");
        set.setColor(0xFF3B82F6); // Blue soft
        set.setDrawValues(false);

        chartWater.setData(new BarData(set));
        chartWater.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));

        CustomMarkerView mv = new CustomMarkerView(getContext(), R.layout.custom_marker_view, "ml");
        mv.setChartView(chartWater);
        chartWater.setMarker(mv);

        chartWater.getData().notifyDataChanged();
        chartWater.notifyDataSetChanged();
        chartWater.animateY(800);
        chartWater.invalidate();
    }

    private void updateWeightChart(List<WeightEntry> data) {
        if (data == null || data.isEmpty()) {
            chartWeight.clear();
            chartWeight.invalidate();
            return;
        }

        List<Entry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();

        if (data.size() == 1) {
            WeightEntry single = data.get(0);
            entries.add(new Entry(0, single.weight));
            labels.add("Bắt đầu");

            entries.add(new Entry(1, single.weight));
            labels.add(DateUtils.shortDayLabel(single.date));
        } else {
            for (int i = 0; i < data.size(); i++) {
                entries.add(new Entry(i, data.get(i).weight));
                labels.add(DateUtils.shortDayLabel(data.get(i).date));
            }
        }

        LineDataSet set = new LineDataSet(entries, "Cân nặng (kg)");
        set.setColor(0xFF00C896); // Primary Green
        set.setCircleColor(0xFF00C896);
        set.setCircleHoleColor(0xFF141F2E);
        set.setCircleRadius(4f);
        set.setCircleHoleRadius(2f);
        set.setLineWidth(2.5f);
        set.setDrawValues(false);
        set.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        
        set.setDrawFilled(true);
        if (getContext() != null) {
            set.setFillDrawable(ContextCompat.getDrawable(getContext(), R.drawable.fade_green));
        } else {
            set.setFillColor(0x3300C896);
        }

        CustomMarkerView mv = new CustomMarkerView(getContext(), R.layout.custom_marker_view, "kg");
        mv.setChartView(chartWeight);
        chartWeight.setMarker(mv);

        chartWeight.setData(new LineData(set));
        chartWeight.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        chartWeight.getData().notifyDataChanged();
        chartWeight.notifyDataSetChanged();
        chartWeight.animateXY(800, 800);
        chartWeight.invalidate();
    }

    private void showWeightDialog() {
        android.widget.EditText et = new android.widget.EditText(getContext());
        et.setInputType(android.view.inputmethod.EditorInfo.TYPE_CLASS_NUMBER | android.view.inputmethod.EditorInfo.TYPE_NUMBER_FLAG_DECIMAL);
        et.setHint("Nhập cân nặng mới (kg)");
        et.setPadding(dpToPx(20), dpToPx(10), dpToPx(20), dpToPx(10));

        new android.app.AlertDialog.Builder(requireContext())
                .setTitle("Cập nhật cân nặng")
                .setView(et)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String val = et.getText().toString();
                    if (!val.isEmpty()) {
                        try {
                            float newWeight = Float.parseFloat(val);
                            saveNewWeight(newWeight);
                        } catch (Exception e) {
                            Toast.makeText(getContext(), "Giá trị không hợp lệ", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void saveNewWeight(float weight) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            // Save WeightEntry
            WeightEntry entry = new WeightEntry();
            entry.date = DateUtils.today();
            entry.weight = weight;
            db.weightEntryDao().insert(entry);

            // Update User & Targets
            User user = db.userDao().getUser();
            if (user != null) {
                user.weight = weight;
                user.targetCalories = com.example.appbctn.utils.HealthCalculator.calculateTargetCalories(user);
                user.targetWaterMl = com.example.appbctn.utils.HealthCalculator.calculateTargetWater(user);
                user.targetProtein = com.example.appbctn.utils.HealthCalculator.calculateTargetProtein(user);
                user.targetCarbs = com.example.appbctn.utils.HealthCalculator.calculateTargetCarbs(user.targetCalories);
                user.targetFat = com.example.appbctn.utils.HealthCalculator.calculateTargetFat(user.targetCalories);
                db.userDao().update(user);
            }

            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isAdded() && getActivity() != null) {
                    Toast.makeText(getContext(), "Đã cập nhật cân nặng mới: " + weight + "kg", Toast.LENGTH_SHORT).show();
                    loadData();
                }
            });
        });
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }

    private void updateSummary(List<MealLogDao.DailyCalorieSummary> calData,
                               List<WaterLogDao.DailyWaterSummary> waterData,
                               List<ExerciseLogDao.DailyExerciseSummary> exData,
                               User user) {
        // Trung bình calo
        float totalCal = 0;
        for (MealLogDao.DailyCalorieSummary d : calData) totalCal += d.totalCalories;
        float avgCal = calData.isEmpty() ? 0 : totalCal / calData.size();
        String targetStr = user != null ? " / " + user.targetCalories + " kcal mục tiêu" : "";
        tvAvgCal.setText(String.format("TB: %.0f kcal/ngày%s", avgCal, targetStr));

        // Trung bình nước
        int totalWater = 0;
        for (WaterLogDao.DailyWaterSummary d : waterData) totalWater += d.amountMl;
        float avgWater = waterData.isEmpty() ? 0 : (float) totalWater / waterData.size();
        tvAvgWater.setText(String.format("TB: %.0f ml/ngày", avgWater));

        // Tổng calo đốt
        int totalBurned = 0;
        for (ExerciseLogDao.DailyExerciseSummary d : exData) totalBurned += d.caloriesBurned;
        tvTotalExercise.setText("Đã đốt: " + totalBurned + " kcal trong " + days + " ngày");
    }

    private void setupChartStyle(BarChart chart) {
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false); // Clean UI
        
        XAxis xAxis = chart.getXAxis();
        xAxis.setTextColor(0xFF94A3B8);
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setDrawAxisLine(false);

        chart.getAxisLeft().setTextColor(0xFF94A3B8);
        chart.getAxisLeft().setDrawAxisLine(false);
        chart.getAxisLeft().setGridColor(0x3394A3B8);
        chart.getAxisLeft().setGridLineWidth(1f);
        chart.getAxisLeft().enableGridDashedLine(10f, 10f, 0f);
        chart.getAxisLeft().setAxisMinimum(0f);
        
        chart.getAxisRight().setEnabled(false);
        chart.setBackgroundColor(0x00000000);
        chart.setDrawGridBackground(false);
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(false);
        chart.setPinchZoom(false);
        chart.setExtraBottomOffset(8f);
    }

    private void setupLineChartStyle(LineChart chart) {
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        
        XAxis xAxis = chart.getXAxis();
        xAxis.setTextColor(0xFF94A3B8);
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(true);
        xAxis.setGridColor(0x3394A3B8);
        xAxis.enableGridDashedLine(10f, 10f, 0f);
        xAxis.setDrawAxisLine(false);
        xAxis.setGranularity(1f);
        xAxis.setGranularityEnabled(true);

        chart.getAxisLeft().setTextColor(0xFF94A3B8);
        chart.getAxisLeft().setDrawAxisLine(false);
        chart.getAxisLeft().setGridColor(0x3394A3B8);
        chart.getAxisLeft().enableGridDashedLine(10f, 10f, 0f);
        
        chart.getAxisRight().setEnabled(false);
        chart.setBackgroundColor(0x00000000);
        chart.setDrawGridBackground(false);
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(false);
        chart.setExtraBottomOffset(8f);
    }
}
