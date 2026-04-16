package com.example.appbctn.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.appbctn.AddFoodActivity;
import com.example.appbctn.R;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.model.MealLog;
import com.example.appbctn.model.MedicationLog;
import com.example.appbctn.utils.DateUtils;
import java.util.List;
import java.util.concurrent.Executors;

public class DiaryFragment extends Fragment {

    private TextView tvDate;
    private LinearLayout llBreakfast, llLunch, llDinner, llSnack, llMedicationItems;
    private TextView tvBreakfastCal, tvLunchCal, tvDinnerCal, tvSnackCal;
    private Button btnPrevDay, btnNextDay, btnAddFood, btnAiPlan, btnAddMedication;
    private AppDatabase db;
    private String currentDate;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_diary, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvDate         = view.findViewById(R.id.tv_diary_date);
        btnPrevDay     = view.findViewById(R.id.btn_prev_day);
        btnNextDay     = view.findViewById(R.id.btn_next_day);
        llBreakfast    = view.findViewById(R.id.ll_breakfast_items);
        llLunch        = view.findViewById(R.id.ll_lunch_items);
        llDinner       = view.findViewById(R.id.ll_dinner_items);
        llSnack        = view.findViewById(R.id.ll_snack_items);
        tvBreakfastCal = view.findViewById(R.id.tv_breakfast_cal);
        tvLunchCal     = view.findViewById(R.id.tv_lunch_cal);
        tvDinnerCal    = view.findViewById(R.id.tv_dinner_cal);
        tvSnackCal     = view.findViewById(R.id.tv_snack_cal);
        btnAddFood     = view.findViewById(R.id.btn_add_food_diary);
        btnAiPlan      = view.findViewById(R.id.btn_ai_plan);
        llMedicationItems = view.findViewById(R.id.ll_medication_items);
        btnAddMedication  = view.findViewById(R.id.btn_add_medication);

        db = AppDatabase.getInstance(requireContext());
        currentDate = DateUtils.today();

        updateDateDisplay();
        loadDiaryData();

        btnPrevDay.setOnClickListener(v -> {
            currentDate = DateUtils.daysAgo(daysDiff(currentDate) + 1);
            updateDateDisplay();
            loadDiaryData();
        });

        btnNextDay.setOnClickListener(v -> {
            String today = DateUtils.today();
            if (!currentDate.equals(today)) {
                currentDate = DateUtils.daysAgo(daysDiff(currentDate) - 1);
                updateDateDisplay();
                loadDiaryData();
            }
        });

        btnAddFood.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), AddFoodActivity.class);
            intent.putExtra("date", currentDate);
            startActivity(intent);
        });

        btnAiPlan.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), com.example.appbctn.MealPlanActivity.class);
            startActivity(intent);
        });

        btnAddMedication.setOnClickListener(v -> showAddMedicationDialog());
    }

    @Override
    public void onResume() {
        super.onResume();
        loadDiaryData();
    }

    private int daysDiff(String date) {
        try {
            String today = DateUtils.today();
            // Tính số ngày chênh lệch đơn giản
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
            long diffMs = sdf.parse(today).getTime() - sdf.parse(date).getTime();
            return (int)(diffMs / (1000 * 60 * 60 * 24));
        } catch (Exception e) { return 0; }
    }

    private void updateDateDisplay() {
        String today = DateUtils.today();
        if (currentDate.equals(today)) {
            tvDate.setText("Hôm nay — " + DateUtils.toDisplayDate(currentDate));
        } else {
            tvDate.setText(DateUtils.toDisplayDate(currentDate));
        }
        // Không cho phép qua ngày mai
        btnNextDay.setAlpha(currentDate.equals(today) ? 0.3f : 1.0f);
        btnNextDay.setEnabled(!currentDate.equals(today));
    }

    private void loadDiaryData() {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<MealLog> logs = db.mealLogDao().getLogsByDateSync(currentDate);
            List<MedicationLog> medLogs = db.medicationLogDao().getLogsByDate(currentDate);

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                if (!isAdded()) return;
                renderMeals(logs);
                renderMedications(medLogs);
            });
        });
    }

    private void renderMeals(List<MealLog> logs) {
        llBreakfast.removeAllViews(); llLunch.removeAllViews();
        llDinner.removeAllViews();   llSnack.removeAllViews();

        float bfCal = 0, lCal = 0, dCal = 0, sCal = 0;

        for (MealLog log : logs) {
            TextView tv = buildMealItem(log);
            switch (log.mealType) {
                case "breakfast": llBreakfast.addView(tv); bfCal += log.totalCalories; break;
                case "lunch":     llLunch.addView(tv);     lCal  += log.totalCalories; break;
                case "dinner":    llDinner.addView(tv);    dCal  += log.totalCalories; break;
                case "snack":     llSnack.addView(tv);     sCal  += log.totalCalories; break;
            }
        }

        tvBreakfastCal.setText(String.format("%.0f kcal", bfCal));
        tvLunchCal.setText(String.format("%.0f kcal", lCal));
        tvDinnerCal.setText(String.format("%.0f kcal", dCal));
        tvSnackCal.setText(String.format("%.0f kcal", sCal));
    }

    private TextView buildMealItem(MealLog log) {
        TextView tv = new TextView(getContext());
        tv.setText(String.format("• %s  %.1f %s  —  %.0f kcal",
                log.foodName, log.quantity,
                log.quantity == 1f ? "phần" : "phần",
                log.totalCalories));
        tv.setTextColor(0xFFCFD8DC);
        tv.setTextSize(13f);
        tv.setPadding(0, 6, 0, 6);

        // Long click để xóa
        tv.setOnLongClickListener(v -> {
            new android.app.AlertDialog.Builder(requireContext())
                    .setTitle("Xóa mục này?")
                    .setMessage(log.foodName + " — " + String.format("%.0f", log.totalCalories) + " kcal")
                    .setPositiveButton("Xóa", (d, w) -> {
                        Executors.newSingleThreadExecutor().execute(() -> {
                            db.mealLogDao().delete(log);
                            requireActivity().runOnUiThread(this::loadDiaryData);
                        });
                    })
                    .setNegativeButton("Hủy", null)
                    .show();
            return true;
        });
        return tv;
    }

    private void renderMedications(List<MedicationLog> logs) {
        llMedicationItems.removeAllViews();
        if (logs.isEmpty()) {
            TextView tv = new TextView(getContext());
            tv.setText("Chưa có lịch uống thuốc");
            tv.setTextColor(0xFF9E9E9E);
            llMedicationItems.addView(tv);
            return;
        }

        for (MedicationLog log : logs) {
            CheckBox cb = new CheckBox(getContext());
            cb.setText(String.format("[%s] %s (%s)", log.time, log.name, log.dosage));
            cb.setTextColor(0xFFCFD8DC);
            cb.setChecked(log.taken);

            cb.setOnCheckedChangeListener((buttonView, isChecked) -> {
                log.taken = isChecked;
                Executors.newSingleThreadExecutor().execute(() -> db.medicationLogDao().update(log));
            });

            cb.setOnLongClickListener(v -> {
                new android.app.AlertDialog.Builder(requireContext())
                        .setTitle("Xóa thuốc này?")
                        .setMessage(log.name + " lúc " + log.time)
                        .setPositiveButton("Xóa", (d, w) -> {
                            Executors.newSingleThreadExecutor().execute(() -> {
                                db.medicationLogDao().delete(log.id);
                                requireActivity().runOnUiThread(this::loadDiaryData);
                            });
                        })
                        .setNegativeButton("Hủy", null)
                        .show();
                return true;
            });
            llMedicationItems.addView(cb);
        }
    }

    private void showAddMedicationDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setTitle("💊 Thêm thuốc uống");

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 16, 48, 16);

        EditText etName = new EditText(requireContext());
        etName.setHint("Tên thuốc (VD: Vitamin C)");
        layout.addView(etName);

        EditText etDose = new EditText(requireContext());
        etDose.setHint("Liều lượng (VD: 1 viên)");
        layout.addView(etDose);

        EditText etTime = new EditText(requireContext());
        etTime.setHint("Giờ uống (VD: 08:00)");
        // Lấy giờ hiện tại làm mặc định
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault());
        etTime.setText(sdf.format(new java.util.Date()));
        layout.addView(etTime);

        builder.setView(layout)
                .setPositiveButton("Lưu", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    String dose = etDose.getText().toString().trim();
                    String time = etTime.getText().toString().trim();

                    if (name.isEmpty() || dose.isEmpty() || time.isEmpty()) {
                        Toast.makeText(getContext(), "Vui lòng nhập đủ thông tin", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    MedicationLog log = new MedicationLog();
                    log.name = name;
                    log.dosage = dose;
                    log.time = time;
                    log.taken = false;
                    log.date = currentDate;

                    Executors.newSingleThreadExecutor().execute(() -> {
                        db.medicationLogDao().insert(log);
                        requireActivity().runOnUiThread(() -> {
                            Toast.makeText(getContext(), "Đã thêm thuốc rào!", Toast.LENGTH_SHORT).show();
                            loadDiaryData();
                        });
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}
