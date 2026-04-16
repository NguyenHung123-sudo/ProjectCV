package com.example.appbctn.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.example.appbctn.model.FoodItem;
import androidx.fragment.app.Fragment;
import com.example.appbctn.AddFoodActivity;
import com.example.appbctn.R;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.model.StepLog;
import com.example.appbctn.model.HeartRateLog;
import com.example.appbctn.model.User;
import com.example.appbctn.utils.DateUtils;
import com.example.appbctn.utils.HealthCalculator;
import com.example.appbctn.utils.RecommendationEngine;
import com.example.appbctn.utils.AppExecutors;
import java.util.Calendar;
import java.util.concurrent.Executor;

public class HomeFragment extends Fragment {

    private TextView tvGreeting, tvDateToday, tvCalLeft, tvCalEaten, tvCalTarget;
    private TextView tvProteinVal, tvCarbsVal, tvFatVal;
    private TextView tvWaterVal, tvWaterTarget;
    private TextView tvBmiVal, tvBmiStatus;
    private TextView tvRecommendEmoji, tvRecommendMsg;
    private TextView tvHomeSteps, tvHomeHr;
    private ProgressBar progressProtein, progressCarbs, progressFat, progressWater;
    private LinearLayout llRecommendFoods, llHomeSteps;
    private Button btnAddFood;

    private AppDatabase db;
    private User currentUser;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvGreeting       = view.findViewById(R.id.tv_greeting);
        tvDateToday      = view.findViewById(R.id.tv_date_today);
        tvCalLeft        = view.findViewById(R.id.tv_cal_left);
        tvCalEaten       = view.findViewById(R.id.tv_cal_eaten);
        tvCalTarget      = view.findViewById(R.id.tv_cal_target);
        tvProteinVal     = view.findViewById(R.id.tv_protein_val);
        tvCarbsVal       = view.findViewById(R.id.tv_carbs_val);
        tvFatVal         = view.findViewById(R.id.tv_fat_val);
        tvWaterVal       = view.findViewById(R.id.tv_water_val);
        tvWaterTarget    = view.findViewById(R.id.tv_water_target);
        tvBmiVal         = view.findViewById(R.id.tv_bmi_val);
        tvBmiStatus      = view.findViewById(R.id.tv_bmi_status);
        tvHomeSteps      = view.findViewById(R.id.tv_home_steps);
        tvHomeHr         = view.findViewById(R.id.tv_home_hr);
        tvRecommendEmoji = view.findViewById(R.id.tv_recommend_emoji);
        tvRecommendMsg   = view.findViewById(R.id.tv_recommend_msg);
        progressProtein  = view.findViewById(R.id.progress_protein);
        progressCarbs    = view.findViewById(R.id.progress_carbs);
        progressFat      = view.findViewById(R.id.progress_fat);
        progressWater    = view.findViewById(R.id.progress_water);
        llRecommendFoods = view.findViewById(R.id.ll_recommend_foods);
        llHomeSteps      = view.findViewById(R.id.ll_home_steps);
        btnAddFood       = view.findViewById(R.id.btn_add_food_home);

        db = AppDatabase.getInstance(requireContext());

        llHomeSteps.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new StepFragment())
                    .addToBackStack(null)
                    .commit();
        });

        btnAddFood.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), AddFoodActivity.class);
            intent.putExtra("date", DateUtils.today());
            startActivity(intent);
        });

        setGreeting();
        loadData();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void setGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greeting;
        if (hour >= 5 && hour < 12)       greeting = "Chào buổi sáng! ☀️";
        else if (hour >= 12 && hour < 18) greeting = "Chào buổi chiều! 🌤️";
        else                              greeting = "Chào buổi tối! 🌙";
        tvGreeting.setText(greeting);

        // Fix: set ngày hôm nay thực thay vì cứng "Hôm nay"
        tvDateToday.setText("Hôm nay  •  " + DateUtils.toDisplayDate(DateUtils.today()));
    }

    private void loadData() {
        String today = DateUtils.today();
        AppExecutors.getInstance().diskIO().execute(() -> {
            currentUser = db.userDao().getUser();
            if (currentUser == null) return;

            // Dùng COALESCE trong DAO nên không còn NPE
            float eaten   = db.mealLogDao().getTotalCaloriesByDateSync(today);
            float protein = db.mealLogDao().getTotalProteinByDateSync(today);
            float carbs   = db.mealLogDao().getTotalCarbsByDateSync(today);
            float fat     = db.mealLogDao().getTotalFatByDateSync(today);
            int burned    = db.exerciseLogDao().getTotalBurnedByDateSync(today);
            int waterMl   = db.waterLogDao().getTotalWaterByDateSync(today);
            StepLog stepLog = db.stepLogDao().getByDate(today);
            int steps     = stepLog != null ? stepLog.steps : 0;
            
            HeartRateLog hrLog = db.heartRateLogDao().getByDate(today);
            int hr = hrLog != null ? hrLog.avgHeartRate : 0;

            float targetWithBurn = currentUser.targetCalories + burned;
            float remaining = targetWithBurn - eaten;

            RecommendationEngine.RecommendationResult rec = RecommendationEngine.recommend(
                    remaining, currentUser.targetProtein, protein,
                    currentUser.targetCarbs, carbs, db.foodItemDao());

            final float fEaten = eaten, fProtein = protein, fCarbs = carbs,
                        fFat = fat, fRem = remaining;
            final int fWater = waterMl, fBurned = burned, fSteps = steps, fHr = hr;
            final RecommendationEngine.RecommendationResult fRec = rec;

            if (!isAdded()) return;
            
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isAdded() && getActivity() != null) {
                    updateUI(fEaten, fProtein, fCarbs, fFat, fRem, fWater, fBurned, fSteps, fHr, fRec);
                }
            });
        });
    }

    private void updateUI(float eaten, float protein, float carbs, float fat,
                          float remaining, int waterMl, int burned, int steps, int hr,
                          RecommendationEngine.RecommendationResult rec) {
        if (currentUser == null || !isAdded()) return;

        // Calo
        tvCalLeft.setText(String.valueOf(Math.max(0, Math.round(remaining))));
        tvCalEaten.setText(String.format("Đã ăn: %d kcal", Math.round(eaten)));
        tvCalTarget.setText(String.format("Mục tiêu: %d kcal%s",
                currentUser.targetCalories,
                burned > 0 ? " + " + burned + " đốt" : ""));

        // Macros
        tvProteinVal.setText(String.format("%.0fg / %.0fg", protein, currentUser.targetProtein));
        tvCarbsVal.setText(String.format("%.0fg / %.0fg", carbs, currentUser.targetCarbs));
        tvFatVal.setText(String.format("%.0fg / %.0fg", fat, currentUser.targetFat));

        progressProtein.setMax(100);
        progressCarbs.setMax(100);
        progressFat.setMax(100);
        progressProtein.setProgress(currentUser.targetProtein > 0
                ? Math.min(100, Math.round(protein / currentUser.targetProtein * 100)) : 0);
        progressCarbs.setProgress(currentUser.targetCarbs > 0
                ? Math.min(100, Math.round(carbs / currentUser.targetCarbs * 100)) : 0);
        progressFat.setProgress(currentUser.targetFat > 0
                ? Math.min(100, Math.round(fat / currentUser.targetFat * 100)) : 0);

        // Nước
        tvWaterVal.setText(waterMl + " ml");
        tvWaterTarget.setText("/ " + currentUser.targetWaterMl + " ml");
        progressWater.setMax(currentUser.targetWaterMl);
        progressWater.setProgress(Math.min(waterMl, currentUser.targetWaterMl));

        // BMI — FIX: bind view mà trước đây bị bỏ sót
        float bmi = HealthCalculator.calculateBMI(currentUser.weight, currentUser.height);
        tvBmiVal.setText(String.format("%.1f", bmi));
        tvBmiStatus.setText(HealthCalculator.getBMIStatus(bmi));
        int bmiColor;
        if (bmi < 18.5f) bmiColor = 0xFF42A5F5;
        else if (bmi < 23f) bmiColor = 0xFF66BB6A;
        else if (bmi < 25f) bmiColor = 0xFFFFCA28;
        else bmiColor = 0xFFEF5350;
        tvBmiVal.setTextColor(bmiColor);

        // Steps & HR
        tvHomeSteps.setText(String.format("%,d bước", steps));
        tvHomeHr.setText(hr > 0 ? hr + " bpm" : "-- bpm");

        // Recommendation
        tvRecommendEmoji.setText(rec.emoji);
        tvRecommendMsg.setText(rec.message);

        // Gợi ý món ăn
        llRecommendFoods.removeAllViews();
        if (rec.suggestions != null && !rec.suggestions.isEmpty()) {
            int show = Math.min(3, rec.suggestions.size());
            for (int i = 0; i < show; i++) {
                FoodItem food = rec.suggestions.get(i);
                TextView tv = new TextView(getContext());
                tv.setText(String.format("• %s — %.0f kcal", food.name, food.calories));
                tv.setTextColor(0xFFB0BEC5);
                tv.setTextSize(13f);
                tv.setPadding(0, 4, 0, 4);
                llRecommendFoods.addView(tv);
            }
        }
    }
}
