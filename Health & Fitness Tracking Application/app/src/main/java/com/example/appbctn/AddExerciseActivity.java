package com.example.appbctn;

import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.model.ExerciseLog;
import com.example.appbctn.model.User;
import com.example.appbctn.utils.DateUtils;
import java.util.concurrent.Executors;

public class AddExerciseActivity extends AppCompatActivity {

    // MET values: Calories = MET × weight(kg) × time(h)
    private static final String[] EXERCISE_NAMES = {
        "🚶 Đi bộ nhẹ", "🚶 Đi bộ nhanh", "🏃 Chạy bộ (8 km/h)",
        "🏃 Chạy nhanh (12 km/h)", "🚴 Đạp xe nhẹ", "🚴 Đạp xe nhanh",
        "🏊 Bơi lội", "💪 Tập gym (tạ)", "🧘 Yoga / Pilates",
        "🏸 Cầu lông", "⚽ Đá bóng", "🏀 Bóng rổ"
    };
    private static final float[] MET_VALUES = {
        2.5f, 3.5f, 8.0f, 11.0f, 4.0f, 8.0f,
        6.0f, 5.0f, 2.5f, 5.5f, 7.0f, 6.5f
    };
    private static final String[] MET_CODES = {
        "walking_slow", "walking_fast", "running_8", "running_12",
        "cycling_slow", "cycling_fast", "swimming", "gym",
        "yoga", "badminton", "football", "basketball"
    };

    private Spinner spinnerExercise;
    private SeekBar seekDuration;
    private TextView tvDuration, tvCalPreview;
    private Button btnSave;
    private AppDatabase db;
    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_exercise);

        spinnerExercise = findViewById(R.id.spinner_exercise);
        seekDuration    = findViewById(R.id.seek_duration);
        tvDuration      = findViewById(R.id.tv_duration_val);
        tvCalPreview    = findViewById(R.id.tv_cal_burned_preview);
        btnSave         = findViewById(R.id.btn_save_exercise);

        db = AppDatabase.getInstance(this);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Thêm bài tập");
        }

        // Setup spinner
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, EXERCISE_NAMES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerExercise.setAdapter(adapter);

        // SeekBar: 5 – 120 phút, bước 5
        seekDuration.setMax(23); // 24 bước × 5 = 120 phút
        seekDuration.setProgress(5); // Mặc định 30 phút
        tvDuration.setText("30 phút");

        // Load user để tính calo
        Executors.newSingleThreadExecutor().execute(() -> {
            currentUser = db.userDao().getUser();
            runOnUiThread(this::updateCalPreview);
        });

        seekDuration.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean user) {
                int mins = (progress + 1) * 5;
                tvDuration.setText(mins + " phút");
                updateCalPreview();
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        spinnerExercise.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> a, android.view.View v, int pos, long id) {
                updateCalPreview();
            }
            @Override public void onNothingSelected(AdapterView<?> a) {}
        });

        btnSave.setOnClickListener(v -> saveExercise());
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }

    private void updateCalPreview() {
        if (currentUser == null) {
            tvCalPreview.setText("Đang tính...");
            return;
        }
        int idx = spinnerExercise.getSelectedItemPosition();
        int mins = (seekDuration.getProgress() + 1) * 5;
        float met = MET_VALUES[idx];
        int cal = Math.round(met * currentUser.weight * (mins / 60f));
        tvCalPreview.setText("🔥 Ước tính đốt: " + cal + " kcal");
    }

    private void saveExercise() {
        if (currentUser == null) {
            Toast.makeText(this, "Chưa tải được thông tin người dùng", Toast.LENGTH_SHORT).show();
            return;
        }
        int idx = spinnerExercise.getSelectedItemPosition();
        int mins = (seekDuration.getProgress() + 1) * 5;
        float met = MET_VALUES[idx];
        int cal = Math.round(met * currentUser.weight * (mins / 60f));

        ExerciseLog log = new ExerciseLog();
        log.exerciseName  = EXERCISE_NAMES[idx];
        log.durationMin   = mins;
        log.caloriesBurned = cal;
        log.date          = DateUtils.today();
        log.timeAdded     = DateUtils.currentTime();
        log.metCode       = MET_CODES[idx];

        Executors.newSingleThreadExecutor().execute(() -> {
            db.exerciseLogDao().insert(log);
            runOnUiThread(() -> {
                Toast.makeText(this,
                        "✓ " + EXERCISE_NAMES[idx] + " — " + mins + " phút — " + cal + " kcal",
                        Toast.LENGTH_LONG).show();
                finish();
            });
        });
    }
}
