package com.example.appbctn;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.example.appbctn.fragment.*;
import com.example.appbctn.utils.FoodDataLoader;
import com.example.appbctn.utils.SharedPrefManager;
import com.example.appbctn.utils.DateUtils;
import com.example.appbctn.model.WeightEntry;
import com.example.appbctn.model.User;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.worker.WaterReminderWorker;
import com.example.appbctn.worker.MedicationReminderWorker;
import com.example.appbctn.worker.StepTrackerService;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import java.util.List;
import java.util.concurrent.Executors;
import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.core.content.ContextCompat;
import androidx.core.app.ActivityCompat;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check setup
        if (!SharedPrefManager.getInstance(this).isSetupDone()) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        // Wire up AI Chat FAB
        ExtendedFloatingActionButton fabAiChat = findViewById(R.id.fab_ai_chat);
        fabAiChat.setOnClickListener(v ->
            startActivity(new Intent(this, AiChatActivity.class)));

        // Preload food data nếu chưa có
        FoodDataLoader.loadIfEmpty(this);

        // Bật nhắc uống nước
        WaterReminderWorker.schedule(this);
        MedicationReminderWorker.schedule(this);
        
        // Bật nhắc nhở thông minh (Bữa ăn, Giấc ngủ)
        com.example.appbctn.receiver.ReminderManager.setupReminders(this);

        // Kiểm tra tất cả quyền hệ thống cần thiết (Thông báo và Bước chân)
        checkAndRequestPermissions();

        // Setup Bottom Navigation
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        loadFragment(new HomeFragment());

        // Auto-Repair: Khởi tạo cân nặng cho user cũ chưa có history
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);
            List<WeightEntry> entries = db.weightEntryDao().getEntriesFrom(DateUtils.daysAgo(30));
            if (entries.isEmpty()) {
                User user = db.userDao().getUser();
                if (user != null) {
                    WeightEntry initial = new WeightEntry();
                    initial.date = DateUtils.today();
                    initial.weight = user.weight;
                    db.weightEntryDao().insert(initial);
                }
            }
        });

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment fragment;
            int id = item.getItemId();
            if (id == R.id.nav_home)    fragment = new HomeFragment();
            else if (id == R.id.nav_diary)  fragment = new DiaryFragment();
            else if (id == R.id.nav_risk)   fragment = new HealthRiskFragment();
            else if (id == R.id.nav_stats)  fragment = new StatsFragment();
            else if (id == R.id.nav_profile) fragment = new ProfileFragment();
            else return false;
            loadFragment(fragment);
            return true;
        });
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    private void checkAndRequestPermissions() {
        boolean needPostNotif = Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED;
        
        boolean isStepEnabled = SharedPrefManager.getInstance(this).isStepTrackerEnabled();
        boolean needActivityRecog = isStepEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED;

        java.util.List<String> perms = new java.util.ArrayList<>();
        if (needPostNotif) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (needActivityRecog) {
            perms.add(Manifest.permission.ACTIVITY_RECOGNITION);
        }

        if (!perms.isEmpty()) {
            ActivityCompat.requestPermissions(this, perms.toArray(new String[0]), 199);
        } else {
            startStepTrackerServiceIfEnabled();
        }
    }

    private void startStepTrackerServiceIfEnabled() {
        if (!SharedPrefManager.getInstance(this).isStepTrackerEnabled()) {
            return;
        }

        boolean hasActivityRecognition = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED;

        if (!hasActivityRecognition) {
            return; // Đợi quyền được cấp xong mới bật
        }
        
        Intent serviceIntent = new Intent(this, StepTrackerService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @androidx.annotation.NonNull String[] permissions, @androidx.annotation.NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 199) {
            // Sau khi người dùng cấp (hoặc từ chối) quyền, vẫn thử bật Service hệ thống nếu đủ điều kiện
            startStepTrackerServiceIfEnabled();
        }
    }
}