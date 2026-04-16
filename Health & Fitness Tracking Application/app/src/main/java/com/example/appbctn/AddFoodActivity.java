package com.example.appbctn;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.model.FoodItem;
import com.example.appbctn.model.MealLog;
import com.example.appbctn.utils.DateUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

// Thêm các thư viện cho Scanner & AI
import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.provider.MediaStore;
import android.Manifest;
import android.content.pm.PackageManager;
import androidx.core.content.ContextCompat;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import com.example.appbctn.api.OpenFoodFactsApi;
import com.example.appbctn.api.OpenFoodResponse;
import com.example.appbctn.utils.FoodClassifier;

public class AddFoodActivity extends AppCompatActivity {

    private EditText etSearch;
    private RecyclerView rvFoods;
    private Spinner spinnerMeal;
    private TextView tvEmpty;
    private AppDatabase db;
    private FoodAdapter adapter;
    private String currentDate;

    private OpenFoodFactsApi openFoodFactsApi;
    private FoodClassifier foodClassifier;

    // Launchers
    private final ActivityResultLauncher<Intent> scanBarcodeLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    String barcode = result.getData().getStringExtra("barcode");
                    if (barcode != null) {
                        fetchProductByBarcode(barcode);
                    }
                }
            }
    );

    private final ActivityResultLauncher<Intent> aiImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    String foodName = result.getData().getStringExtra("food_name");
                    if (foodName != null && !foodName.isEmpty()) {
                        Toast.makeText(this, "AI dự đoán: " + foodName, Toast.LENGTH_SHORT).show();
                        etSearch.setText(foodName);
                    }
                }
            }
    );

    private final ActivityResultLauncher<String> requestCameraLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            isGranted -> {
                if (isGranted) {
                    launchAiCamera();
                } else {
                    Toast.makeText(this, "Cần cấp quyền Camera để dùng AI!", Toast.LENGTH_SHORT).show();
                }
            }
    );

    private void launchAiCamera() {
        Intent aiIntent = new Intent(this, AiScannerActivity.class);
        aiImageLauncher.launch(aiIntent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_food);

        currentDate = getIntent().getStringExtra("date");
        if (currentDate == null) currentDate = DateUtils.today();

        etSearch      = findViewById(R.id.et_search_food);
        rvFoods       = findViewById(R.id.rv_foods);
        spinnerMeal   = findViewById(R.id.spinner_meal_type);
        tvEmpty       = findViewById(R.id.tv_empty_food);

        Button btnScan = findViewById(R.id.btn_scan_barcode);
        Button btnAi = findViewById(R.id.btn_ai_recognize);

        btnScan.setOnClickListener(v -> scanBarcodeLauncher.launch(new Intent(this, ScannerActivity.class)));
        btnAi.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchAiCamera();
            } else {
                requestCameraLauncher.launch(Manifest.permission.CAMERA);
            }
        });

        // Initialize API & Classifier
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://world.openfoodfacts.org/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        openFoodFactsApi = retrofit.create(OpenFoodFactsApi.class);

        foodClassifier = new FoodClassifier(this);

        db = AppDatabase.getInstance(this);

        // Setup spinner bữa ăn
        String[] mealTypes = {"🌅 Bữa sáng", "☀️ Bữa trưa", "🌙 Bữa tối", "🍎 Ăn vặt"};
        ArrayAdapter<String> mealAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, mealTypes);
        mealAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMeal.setAdapter(mealAdapter);

        // Tự chọn bữa theo giờ
        int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        if (hour < 10) spinnerMeal.setSelection(0);
        else if (hour < 14) spinnerMeal.setSelection(1);
        else if (hour < 20) spinnerMeal.setSelection(2);
        else spinnerMeal.setSelection(3);

        // Setup RecyclerView
        adapter = new FoodAdapter();
        rvFoods.setLayoutManager(new LinearLayoutManager(this));
        rvFoods.setAdapter(adapter);

        // Setup back button
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Thêm món ăn");
        }

        // Search listener
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { searchFood(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });

        // Tải toàn bộ danh sách ban đầu
        searchFood("");
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void searchFood(String query) {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<FoodItem> results = db.foodItemDao().searchFoodsSync(query.trim());
            runOnUiThread(() -> {
                adapter.setData(results);
                tvEmpty.setVisibility(results.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
            });
        });
    }

    private void fetchProductByBarcode(String barcode) {
        Toast.makeText(this, "Đang tra cứu mã vạch: " + barcode + "...", Toast.LENGTH_SHORT).show();

        Executors.newSingleThreadExecutor().execute(() -> {
            // 1. Tìm trong DB Offline trước
            FoodItem localFood = db.foodItemDao().getFoodByBarcodeSync(barcode);
            if (localFood != null) {
                runOnUiThread(() -> showAddDialog(localFood));
                return;
            }

            // 2. Không có thì lên API
            openFoodFactsApi.getProductByBarcode(barcode).enqueue(new Callback<OpenFoodResponse>() {
                @Override
                public void onResponse(Call<OpenFoodResponse> call, Response<OpenFoodResponse> response) {
                    if (response.isSuccessful() && response.body() != null && response.body().status == 1) {
                        OpenFoodResponse.Product p = response.body().product;
                        FoodItem food = new FoodItem();
                        food.name = p.productName != null ? p.productName : "Sản phẩm mã " + barcode;
                        food.calories = p.nutriments != null ? p.nutriments.energyKcal : 0;
                        food.protein = p.nutriments != null ? p.nutriments.proteins : 0;
                        food.carbs = p.nutriments != null ? p.nutriments.carbs : 0;
                        food.fat = p.nutriments != null ? p.nutriments.fat : 0;
                        food.servingUnit = "100g";
                        food.barcode = barcode; // Lưu lại barcode

                        // Tự động Add zô CSDL ngầm để quét offline lần sau
                        Executors.newSingleThreadExecutor().execute(() -> db.foodItemDao().insert(food));
                        
                        runOnUiThread(() -> showAddDialog(food));
                    } else {
                        // Gọi API thất bại / Không tìm thấy
                        runOnUiThread(() -> showManualInputDialog(barcode));
                    }
                }

                @Override
                public void onFailure(Call<OpenFoodResponse> call, Throwable t) {
                    runOnUiThread(() -> showManualInputDialog(barcode));
                }
            });
        });
    }

    private void showManualInputDialog(String barcode) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Sản phẩm mới (Mã: " + barcode + ")");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 16, 48, 16);

        TextView tvHint = new TextView(this);
        tvHint.setText("Hệ thống chưa có sẵn mã này. Bạn có thể tự nhập Kcal để App học và ghi nhớ cho lần sau nhé!");
        tvHint.setTextColor(0xFF9E9E9E);
        tvHint.setPadding(0, 0, 0, 16);
        layout.addView(tvHint);

        EditText etName = new EditText(this);
        etName.setHint("Tên sản phẩm (Vd: Sting Dâu)");
        layout.addView(etName);

        EditText etCal = new EditText(this);
        etCal.setHint("Lượng Calo Kcal (Vd: 250)");
        etCal.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layout.addView(etCal);

        builder.setView(layout)
                .setPositiveButton("Thêm vào DB", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    String calStr = etCal.getText().toString().trim();
                    if (name.isEmpty() || calStr.isEmpty()) {
                        Toast.makeText(this, "Vui lòng gõ tên và Kcal", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    FoodItem food = new FoodItem();
                    food.name = name;
                    try { food.calories = Float.parseFloat(calStr); } catch (Exception e) { food.calories = 100; }
                    food.protein = 0;
                    food.carbs = 0;
                    food.fat = 0;
                    food.servingUnit = "1 cái/chai";
                    food.barcode = barcode;

                    Executors.newSingleThreadExecutor().execute(() -> {
                        db.foodItemDao().insert(food);
                        // Cho DB vài mili-giây để lưu, rồi dùng luôn Obj này
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Đã học sản phẩm mới!", Toast.LENGTH_SHORT).show();
                            showAddDialog(food);
                        });
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showAddDialog(FoodItem food) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Thêm: " + food.name);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 16, 48, 16);

        // Thông tin macro
        TextView tvInfo = new TextView(this);
        tvInfo.setText(String.format("%.0f kcal / %s | Đ: %.0fg  T: %.0fg  B: %.0fg",
                food.calories, food.servingUnit,
                food.protein, food.carbs, food.fat));
        tvInfo.setTextColor(0xFFB0BEC5);
        tvInfo.setTextSize(13f);
        tvInfo.setPadding(0, 0, 0, 16);
        layout.addView(tvInfo);

        // Nhập số lượng
        EditText etQty = new EditText(this);
        etQty.setHint("Số suất (mặc định: 1.0)");
        etQty.setText("1");
        etQty.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layout.addView(etQty);

        // Preview calo real-time
        TextView tvPreview = new TextView(this);
        tvPreview.setTextColor(0xFF26C6DA);
        tvPreview.setTextSize(14f);
        tvPreview.setPadding(0, 12, 0, 0);
        tvPreview.setText(String.format("→ %.0f kcal", food.calories));
        layout.addView(tvPreview);

        etQty.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {
                try {
                    float q = Float.parseFloat(s.toString());
                    tvPreview.setText(String.format("→ %.0f kcal  |  Đ: %.0fg  T: %.0fg  B: %.0fg",
                            food.calories * q, food.protein * q, food.carbs * q, food.fat * q));
                } catch (Exception ignored) {}
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        builder.setView(layout)
                .setPositiveButton("Thêm vào nhật ký", (d, w) -> {
                    try {
                        float qty = Float.parseFloat(etQty.getText().toString().trim());
                        if (qty <= 0) qty = 1f;
                        addToLog(food, qty);
                    } catch (Exception e) {
                        addToLog(food, 1f);
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void addToLog(FoodItem food, float qty) {
        String[] mealKeys = {"breakfast", "lunch", "dinner", "snack"};
        String mealType = mealKeys[spinnerMeal.getSelectedItemPosition()];

        MealLog log = new MealLog();
        log.foodId         = food.id;
        log.foodName       = food.name;
        log.mealType       = mealType;
        log.quantity       = qty;
        log.totalCalories  = food.calories * qty;
        log.totalProtein   = food.protein * qty;
        log.totalCarbs     = food.carbs * qty;
        log.totalFat       = food.fat * qty;
        log.date           = currentDate;
        log.timeAdded      = DateUtils.currentTime();

        Executors.newSingleThreadExecutor().execute(() -> {
            db.mealLogDao().insert(log);
            runOnUiThread(() -> {
                Toast.makeText(this,
                        "✓ Đã thêm " + food.name + " vào " + spinnerMeal.getSelectedItem(),
                        Toast.LENGTH_SHORT).show();
                finish(); // Quay lại diary
            });
        });
    }

    // ===== Inner Adapter =====
    private class FoodAdapter extends RecyclerView.Adapter<FoodAdapter.VH> {
        private List<FoodItem> items = new ArrayList<>();

        void setData(List<FoodItem> data) {
            this.items = data;
            notifyDataSetChanged();
        }

        @Override
        public VH onCreateViewHolder(android.view.ViewGroup parent, int viewType) {
            android.view.View v = android.view.LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_food_search, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH holder, int pos) {
            FoodItem food = items.get(pos);
            holder.tvName.setText(food.name);
            holder.tvCal.setText(String.format("%.0f kcal / %s", food.calories, food.servingUnit));
            holder.tvMacro.setText(String.format("Đ:%.0fg  T:%.0fg  B:%.0fg",
                    food.protein, food.carbs, food.fat));
            holder.itemView.setOnClickListener(v -> showAddDialog(food));
        }

        @Override public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvCal, tvMacro;
            VH(android.view.View v) {
                super(v);
                tvName  = v.findViewById(R.id.tv_food_name);
                tvCal   = v.findViewById(R.id.tv_food_cal);
                tvMacro = v.findViewById(R.id.tv_food_macro);
            }
        }
    }
}
