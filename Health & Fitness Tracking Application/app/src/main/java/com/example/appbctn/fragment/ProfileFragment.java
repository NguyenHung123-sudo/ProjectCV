package com.example.appbctn.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.appbctn.AddExerciseActivity;
import com.example.appbctn.OnboardingActivity;
import com.example.appbctn.R;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.model.User;
import com.example.appbctn.model.WeightEntry;
import com.example.appbctn.utils.DateUtils;
import com.example.appbctn.utils.HealthCalculator;
import com.example.appbctn.utils.HealthConnectManager;
import com.example.appbctn.utils.SharedPrefManager;
import com.example.appbctn.utils.PdfReportGenerator;
import com.example.appbctn.EditProfileActivity;
import android.net.Uri;
import java.util.concurrent.Executors;
import de.hdodenhof.circleimageview.CircleImageView;

public class ProfileFragment extends Fragment {

    private TextView tvName, tvEmail, tvBmiVal, tvBmiStatus, tvBmrVal, tvTdeeVal;
    private TextView tvGoal, tvActivity, tvHeight, tvWeight;
    private CircleImageView ivAvatar;
    private Button btnEditProfile, btnLogWeight, btnAddExercise, btnLogout, btnExportPdf, btnSyncHealth;
    private AppDatabase db;
    private User currentUser;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvName         = view.findViewById(R.id.tv_profile_name);
        tvEmail        = view.findViewById(R.id.tv_profile_email);
        tvBmiVal       = view.findViewById(R.id.tv_profile_bmi);
        tvBmiStatus    = view.findViewById(R.id.tv_profile_bmi_status);
        tvBmrVal       = view.findViewById(R.id.tv_profile_bmr);
        tvTdeeVal      = view.findViewById(R.id.tv_profile_tdee);
        tvGoal         = view.findViewById(R.id.tv_profile_goal);
        tvActivity     = view.findViewById(R.id.tv_profile_activity);
        tvHeight       = view.findViewById(R.id.tv_profile_height);
        tvWeight       = view.findViewById(R.id.tv_profile_weight);
        btnEditProfile = view.findViewById(R.id.btn_edit_profile);
        btnLogWeight   = view.findViewById(R.id.btn_log_weight);
        btnAddExercise = view.findViewById(R.id.btn_add_exercise);
        btnLogout       = view.findViewById(R.id.btn_logout_app);
        btnExportPdf   = view.findViewById(R.id.btn_export_pdf);
        btnSyncHealth  = view.findViewById(R.id.btn_sync_health);
        ivAvatar       = view.findViewById(R.id.iv_profile_avatar);

        db = AppDatabase.getInstance(requireContext());

        btnEditProfile.setOnClickListener(v -> {
            startActivity(new Intent(getActivity(), EditProfileActivity.class));
        });
        btnLogWeight.setOnClickListener(v -> showLogWeightDialog());
        btnAddExercise.setOnClickListener(v ->
                startActivity(new Intent(getActivity(), AddExerciseActivity.class)));
        btnLogout.setOnClickListener(v -> confirmLogout());
        
        btnExportPdf.setOnClickListener(v -> {
            if (currentUser != null) {
                PdfReportGenerator.generateAndSave(requireContext(), currentUser);
            } else {
                Toast.makeText(requireContext(), "Dữ liệu chưa tải xong", Toast.LENGTH_SHORT).show();
            }
        });
        
        btnSyncHealth.setOnClickListener(v -> {
            if (HealthConnectManager.isSupported(requireContext())) {
                Toast.makeText(requireContext(), "Health Connect khả dụng! Hãy vào cài đặt máy hoặc Google Fit để cấu hình quyền.", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(requireContext(), "Thiết bị không hỗ trợ Health Connect hoặc chưa cài ứng dụng này.", Toast.LENGTH_LONG).show();
            }
        });

        loadProfile();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadProfile();
    }

    private void loadProfile() {
        Executors.newSingleThreadExecutor().execute(() -> {
            currentUser = db.userDao().getUser();
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                if (!isAdded() || currentUser == null) return;
                updateUI();
            });
        });
    }

    private void updateUI() {
        float bmi = HealthCalculator.calculateBMI(currentUser.weight, currentUser.height);
        float bmr = HealthCalculator.calculateBMR(currentUser);
        float tdee = HealthCalculator.calculateTDEE(currentUser);

        tvName.setText(currentUser.name);
        
        String displayEmail = currentUser.email;
        if (displayEmail == null || displayEmail.isEmpty()) {
            displayEmail = SharedPrefManager.getInstance(requireContext()).getUserEmail();
        }
        tvEmail.setText(displayEmail);
        
        tvBmiVal.setText(String.format("%.1f", bmi));
        tvBmiStatus.setText(HealthCalculator.getBMIStatus(bmi));
        tvBmrVal.setText(String.format("%.0f kcal", bmr));
        tvTdeeVal.setText(String.format("%.0f kcal", tdee));
        tvGoal.setText(HealthCalculator.getGoalLabel(currentUser.goal));
        tvActivity.setText(HealthCalculator.getActivityLabel(currentUser.activityLevel));
        tvHeight.setText(String.format("%.0f cm", currentUser.height));
        tvWeight.setText(String.format("%.1f kg", currentUser.weight));

        // Màu BMI
        int bmiColor;
        if (bmi < 18.5f) bmiColor = 0xFF42A5F5;
        else if (bmi < 23f) bmiColor = 0xFF66BB6A;
        else if (bmi < 25f) bmiColor = 0xFFFFCA28;
        else bmiColor = 0xFFEF5350;
        tvBmiVal.setTextColor(bmiColor);
        tvBmiStatus.setTextColor(bmiColor);

        // Avatar
        if (currentUser.avatarUri != null && !currentUser.avatarUri.isEmpty()) {
            try {
                ivAvatar.setImageURI(Uri.parse(currentUser.avatarUri));
            } catch (Exception e) {}
        } else {
            ivAvatar.setImageResource(R.drawable.ic_profile);
        }
    }

    private void showLogWeightDialog() {
        EditText et = new EditText(requireContext());
        if (currentUser != null)
            et.setText(String.format("%.1f", currentUser.weight));
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        et.setPadding(40, 20, 40, 20);
        et.setTextColor(0xFFFFFFFF);
        et.setHintTextColor(0xFFB0BEC5);

        new android.app.AlertDialog.Builder(requireContext())
                .setTitle("⚖️ Ghi cân nặng hôm nay")
                .setView(et)
                .setPositiveButton("Lưu", (d, w) -> {
                    try {
                        float kg = Float.parseFloat(et.getText().toString().trim());
                        if (kg < 20 || kg > 300) {
                            Toast.makeText(getContext(), "Cân nặng không hợp lệ", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        Executors.newSingleThreadExecutor().execute(() -> {
                            // Lưu vào WeightEntry
                            WeightEntry entry = new WeightEntry();
                            entry.date = DateUtils.today();
                            entry.weight = kg;
                            db.weightEntryDao().insert(entry);

                            // Cập nhật User.weight
                            if (currentUser != null) {
                                currentUser.weight = kg;
                                currentUser.targetCalories = HealthCalculator.calculateTargetCalories(currentUser);
                                currentUser.targetWaterMl = HealthCalculator.calculateTargetWater(currentUser);
                                currentUser.targetProtein = HealthCalculator.calculateTargetProtein(currentUser);
                                currentUser.targetCarbs = HealthCalculator.calculateTargetCarbs(currentUser.targetCalories);
                                currentUser.targetFat = HealthCalculator.calculateTargetFat(currentUser.targetCalories);
                                db.userDao().update(currentUser);
                            }

                            if (!isAdded()) return;
                            requireActivity().runOnUiThread(() -> {
                                Toast.makeText(getContext(), "Đã lưu " + kg + " kg ✓", Toast.LENGTH_SHORT).show();
                                loadProfile();
                            });
                        });
                    } catch (Exception e) {
                        Toast.makeText(getContext(), "Số không hợp lệ", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }



    private void confirmLogout() {
        new android.app.AlertDialog.Builder(requireContext())
                .setTitle("⚠️ Đăng xuất tài khoản?")
                .setMessage("Bạn có chắc chắn muốn đăng xuất không? Dữ liệu của bạn vẫn được lưu an toàn.")
                .setPositiveButton("Đăng xuất", (d, w) -> {
                    Executors.newSingleThreadExecutor().execute(() -> {
                        SharedPrefManager.getInstance(requireContext()).logout();
                        AppDatabase.clearInstance(); // Đóng DB của user cũ
                        
                        if (!isAdded()) return;
                        requireActivity().runOnUiThread(() -> {
                            Intent intent = new Intent(getActivity(), com.example.appbctn.LoginActivity.class);
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                        });
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}
