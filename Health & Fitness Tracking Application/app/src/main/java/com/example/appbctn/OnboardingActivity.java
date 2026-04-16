package com.example.appbctn;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.model.User;
import com.example.appbctn.model.WeightEntry;
import com.example.appbctn.utils.DateUtils;
import com.example.appbctn.utils.HealthCalculator;
import com.example.appbctn.utils.SharedPrefManager;
import java.util.concurrent.Executors;

public class OnboardingActivity extends AppCompatActivity {

    private EditText etName, etAge, etHeight, etWeight;
    private Spinner spinnerGender, spinnerActivity, spinnerGoal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        etName    = findViewById(R.id.et_name);
        etAge     = findViewById(R.id.et_age);
        etHeight  = findViewById(R.id.et_height);
        etWeight  = findViewById(R.id.et_weight);
        spinnerGender   = findViewById(R.id.spinner_gender);
        spinnerActivity = findViewById(R.id.spinner_activity);
        spinnerGoal     = findViewById(R.id.spinner_goal);

        // Setup Spinner adapters
        String[] genders   = {"Nam", "Nữ"};
        String[] activities = {"Ít vận động", "Vừa phải (3-5 ngày/tuần)", "Nhiều (hàng ngày)"};
        String[] goals     = {"Giảm 0.5 kg/tuần", "Giảm 1 kg/tuần", "Duy trì cân nặng", "Tăng cân"};

        spinnerGender.setAdapter(
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, genders));
        spinnerActivity.setAdapter(
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, activities));
        spinnerGoal.setAdapter(
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, goals));

        // Set simple dropdown style
        ((ArrayAdapter) spinnerGender.getAdapter()).setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        ((ArrayAdapter) spinnerActivity.getAdapter()).setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        ((ArrayAdapter) spinnerGoal.getAdapter()).setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        Button btnSave = findViewById(R.id.btn_save);
        btnSave.setOnClickListener(v -> saveAndContinue());
        
        // Tự động điền Tên đã đăng ký
        String savedName = SharedPrefManager.getInstance(this).getUserName();
        if (!TextUtils.isEmpty(savedName)) {
            etName.setText(savedName);
        }
    }

    private void saveAndContinue() {
        String name = etName.getText().toString().trim();
        String ageStr    = etAge.getText().toString().trim();
        String heightStr = etHeight.getText().toString().trim();
        String weightStr = etWeight.getText().toString().trim();

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(ageStr)
                || TextUtils.isEmpty(heightStr) || TextUtils.isEmpty(weightStr)) {
            Toast.makeText(this, "Vui lòng điền đầy đủ thông tin!", Toast.LENGTH_SHORT).show();
            return;
        }

        int age;
        float height, weight;
        try {
            age    = Integer.parseInt(ageStr);
            height = Float.parseFloat(heightStr);
            weight = Float.parseFloat(weightStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Tuổi, chiều cao, cân nặng phải là số hợp lệ!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (age < 10 || age > 120) { Toast.makeText(this, "Tuổi không hợp lệ (10-120)!", Toast.LENGTH_SHORT).show(); return; }
        if (height < 100 || height > 250) { Toast.makeText(this, "Chiều cao không hợp lệ (100-250 cm)!", Toast.LENGTH_SHORT).show(); return; }
        if (weight < 20 || weight > 300) { Toast.makeText(this, "Cân nặng không hợp lệ (20-300 kg)!", Toast.LENGTH_SHORT).show(); return; }

        // Map spinner selection to model values
        String gender = spinnerGender.getSelectedItemPosition() == 0 ? "male" : "female";
        int activityLevel = spinnerActivity.getSelectedItemPosition() + 1; // 1,2,3
        String[] goalValues = {"lose_0.5", "lose_1", "maintain", "gain"};
        String goal = goalValues[spinnerGoal.getSelectedItemPosition()];

        User user = new User();
        user.name          = name;
        user.email         = SharedPrefManager.getInstance(this).getUserEmail();
        user.age           = age;
        user.gender        = gender;
        user.height        = height;
        user.weight        = weight;
        user.activityLevel = activityLevel;
        user.goal          = goal;

        // Calculate targets
        user.targetCalories = HealthCalculator.calculateTargetCalories(user);
        user.targetWaterMl  = HealthCalculator.calculateTargetWater(user);
        user.targetProtein  = HealthCalculator.calculateTargetProtein(user);
        user.targetCarbs    = HealthCalculator.calculateTargetCarbs(user.targetCalories);
        user.targetFat      = HealthCalculator.calculateTargetFat(user.targetCalories);

        // Save to DB on background thread
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);
            long rowId = db.userDao().insertGetId(user);
            
            // Lưu mục cân nặng đầu tiên để có dữ liệu thống kê
            WeightEntry weightEntry = new WeightEntry();
            weightEntry.weight = user.weight;
            weightEntry.date = DateUtils.today();
            db.weightEntryDao().insert(weightEntry);
            SharedPrefManager prefs = SharedPrefManager.getInstance(this);
            prefs.setUserId((int) rowId);
            prefs.setUserName(name);
            prefs.setSetupDone(true);

            runOnUiThread(() -> {
                Toast.makeText(this,
                        "Chào mừng " + name + "! Mục tiêu: " + user.targetCalories + " kcal/ngày",
                        Toast.LENGTH_LONG).show();
                startActivity(new Intent(this, MainActivity.class));
                finish();
            });
        });
    }
}
