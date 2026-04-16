package com.example.appbctn;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.model.User;
import com.example.appbctn.utils.AppExecutors;
import com.example.appbctn.utils.HealthCalculator;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

import de.hdodenhof.circleimageview.CircleImageView;

public class EditProfileActivity extends AppCompatActivity {

    private ImageView btnBack;
    private CircleImageView ivAvatar;
    private View rlAvatarContainer;
    
    private TextInputEditText etName, etAge, etHeight, etWeight;
    private AutoCompleteTextView spinGender, spinActivity, spinGoal;
    private Button btnSave;

    private AppDatabase db;
    private User currentUser;
    
    private String selectedAvatarUri = null;

    // Laucher sử dụng API PickVisualMedia chuẩn của Android 13+
    private final ActivityResultLauncher<androidx.activity.result.PickVisualMediaRequest> pickMedia =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    try {
                        // Đọc ảnh từ URI của hệ thống và copy vào bộ nhớ cục bộ (internal storage)
                        // Giúp cho ảnh không bị mất quyền truy cập sau khi app khởi động lại
                        File avatarFile = new File(getFilesDir(), "avatar_" + System.currentTimeMillis() + ".jpg");
                        InputStream is = getContentResolver().openInputStream(uri);
                        OutputStream os = new FileOutputStream(avatarFile);
                        byte[] buffer = new byte[1024];
                        int length;
                        while ((length = is.read(buffer)) > 0) {
                            os.write(buffer, 0, length);
                        }
                        os.close();
                        is.close();

                        selectedAvatarUri = Uri.fromFile(avatarFile).toString();
                        
                        // Hiển thị trực tiếp lên UI (tạm gán trực tiếp URI)
                        ivAvatar.setImageURI(Uri.parse(selectedAvatarUri));
                    } catch (Exception e) {
                        Toast.makeText(this, "Không thể tải ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }
            });

    private final String[] GENDER_OPTIONS = {"male", "female"};
    private final String[] ACTIVITY_OPTIONS = {"Ít vận động", "Vận động vừa", "Vận động nhiều"};
    private final String[] GOAL_OPTIONS = {"Giảm 0.5kg/tuần", "Giảm 1kg/tuần", "Giữ cân", "Tăng cân"};
    private final String[] GOAL_KEYS = {"lose_0.5", "lose_1", "maintain", "gain"};

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        db = AppDatabase.getInstance(this);

        btnBack = findViewById(R.id.btn_back_edit_profile);
        ivAvatar = findViewById(R.id.iv_edit_avatar);
        rlAvatarContainer = findViewById(R.id.rl_avatar_container);
        
        etName = findViewById(R.id.et_edit_name);
        etAge = findViewById(R.id.et_edit_age);
        etHeight = findViewById(R.id.et_edit_height);
        etWeight = findViewById(R.id.et_edit_weight);
        
        spinGender = findViewById(R.id.spin_edit_gender);
        spinActivity = findViewById(R.id.spin_edit_activity);
        spinGoal = findViewById(R.id.spin_edit_goal);
        btnSave = findViewById(R.id.btn_save_profile);

        setupSpinners();

        btnBack.setOnClickListener(v -> finish());
        
        rlAvatarContainer.setOnClickListener(v -> {
            // Mở thư viện ảnh
            pickMedia.launch(new androidx.activity.result.PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        });

        btnSave.setOnClickListener(v -> saveProfile());

        loadCurrentProfile();
    }

    private void setupSpinners() {
        ArrayAdapter<String> genderAdapter = new ArrayAdapter<>(this, R.layout.item_dropdown_menu, new String[]{"Nam", "Nữ"});
        spinGender.setAdapter(genderAdapter);

        ArrayAdapter<String> activityAdapter = new ArrayAdapter<>(this, R.layout.item_dropdown_menu, ACTIVITY_OPTIONS);
        spinActivity.setAdapter(activityAdapter);

        ArrayAdapter<String> goalAdapter = new ArrayAdapter<>(this, R.layout.item_dropdown_menu, GOAL_OPTIONS);
        spinGoal.setAdapter(goalAdapter);
    }

    private void loadCurrentProfile() {
        AppExecutors.getInstance().diskIO().execute(() -> {
            currentUser = db.userDao().getUser();
            if (currentUser != null) {
                AppExecutors.getInstance().mainThread().execute(() -> {
                    etName.setText(currentUser.name);
                    etAge.setText(String.valueOf(currentUser.age));
                    etHeight.setText(String.valueOf(currentUser.height));
                    etWeight.setText(String.valueOf(currentUser.weight));

                    if ("female".equals(currentUser.gender)) {
                        spinGender.setText("Nữ", false);
                    } else {
                        spinGender.setText("Nam", false);
                    }

                    if (currentUser.activityLevel >= 1 && currentUser.activityLevel <= 3) {
                        spinActivity.setText(ACTIVITY_OPTIONS[currentUser.activityLevel - 1], false);
                    }

                    for (int i = 0; i < GOAL_KEYS.length; i++) {
                        if (GOAL_KEYS[i].equals(currentUser.goal)) {
                            spinGoal.setText(GOAL_OPTIONS[i], false);
                            break;
                        }
                    }

                    if (currentUser.avatarUri != null && !currentUser.avatarUri.isEmpty()) {
                        selectedAvatarUri = currentUser.avatarUri;
                        try {
                            ivAvatar.setImageURI(Uri.parse(selectedAvatarUri));
                        } catch (Exception e) {
                            // Lỗi khi load ảnh đã bị xóa, fallback về mặc định
                        }
                    }
                });
            }
        });
    }

    private void saveProfile() {
        if (currentUser == null) return;

        try {
            String name = etName.getText().toString().trim();
            int age = Integer.parseInt(etAge.getText().toString().trim());
            float height = Float.parseFloat(etHeight.getText().toString().trim());
            float weight = Float.parseFloat(etWeight.getText().toString().trim());

            if (name.isEmpty() || age <= 0 || height <= 0 || weight <= 0) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin hợp lệ", Toast.LENGTH_SHORT).show();
                return;
            }

            String genderText = spinGender.getText().toString();
            String gender = genderText.equals("Nữ") ? "female" : "male";
            
            String activityText = spinActivity.getText().toString();
            int activityLevelRaw = java.util.Arrays.asList(ACTIVITY_OPTIONS).indexOf(activityText) + 1;
            final int activityLevel = activityLevelRaw <= 0 ? 2 : activityLevelRaw; // Default = 2

            String goalText = spinGoal.getText().toString();
            int goalIndex = java.util.Arrays.asList(GOAL_OPTIONS).indexOf(goalText);
            final String goal = GOAL_KEYS[goalIndex >= 0 ? goalIndex : 2]; // Default maintain

            btnSave.setEnabled(false);
            btnSave.setText("ĐANG LƯU...");

            AppExecutors.getInstance().diskIO().execute(() -> {
                currentUser.name = name;
                currentUser.age = age;
                currentUser.height = height;
                currentUser.weight = weight;
                currentUser.gender = gender;
                currentUser.activityLevel = activityLevel;
                currentUser.goal = goal;

                if (selectedAvatarUri != null) {
                    currentUser.avatarUri = selectedAvatarUri;
                }

                // Tính toán lại toàn bộ chỉ số dinh dưỡng
                currentUser.targetCalories = HealthCalculator.calculateTargetCalories(currentUser);
                currentUser.targetWaterMl = HealthCalculator.calculateTargetWater(currentUser);
                currentUser.targetProtein = HealthCalculator.calculateTargetProtein(currentUser);
                currentUser.targetCarbs = HealthCalculator.calculateTargetCarbs(currentUser.targetCalories);
                currentUser.targetFat = HealthCalculator.calculateTargetFat(currentUser.targetCalories);

                db.userDao().update(currentUser);
                
                // Đồng bộ cân nặng mới vào WeightEntry hôm nay
                com.example.appbctn.model.WeightEntry entry = new com.example.appbctn.model.WeightEntry();
                entry.date = com.example.appbctn.utils.DateUtils.today();
                entry.weight = weight;
                db.weightEntryDao().insert(entry);

                AppExecutors.getInstance().mainThread().execute(() -> {
                    Toast.makeText(this, "Cập nhật hồ sơ thành công!", Toast.LENGTH_SHORT).show();
                    finish();
                });
            });

        } catch (NumberFormatException e) {
            Toast.makeText(this, "Số nhập vào không hợp lệ", Toast.LENGTH_SHORT).show();
        }
    }
}
