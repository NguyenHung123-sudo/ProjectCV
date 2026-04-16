package com.example.appbctn.fragment;

import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.appbctn.R;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.model.User;
import com.example.appbctn.model.WaterLog;
import com.example.appbctn.utils.DateUtils;
import java.util.List;
import java.util.concurrent.Executors;

public class WaterFragment extends Fragment {

    private TextView tvWaterAmount, tvWaterTarget, tvWaterPercent;
    private ProgressBar progressWater;
    private LinearLayout llWaterHistory;
    private Button btn250, btn500, btn750, btnCustom;
    private AppDatabase db;
    private User currentUser;
    private int totalToday = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_water, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvWaterAmount  = view.findViewById(R.id.tv_water_amount);
        tvWaterTarget  = view.findViewById(R.id.tv_water_target_full);
        tvWaterPercent = view.findViewById(R.id.tv_water_percent);
        progressWater  = view.findViewById(R.id.progress_water_full);
        llWaterHistory = view.findViewById(R.id.ll_water_history);
        btn250         = view.findViewById(R.id.btn_add_250);
        btn500         = view.findViewById(R.id.btn_add_500);
        btn750         = view.findViewById(R.id.btn_add_750);
        btnCustom      = view.findViewById(R.id.btn_add_custom);

        db = AppDatabase.getInstance(requireContext());

        btn250.setOnClickListener(v -> addWater(250));
        btn500.setOnClickListener(v -> addWater(500));
        btn750.setOnClickListener(v -> addWater(750));
        btnCustom.setOnClickListener(v -> showCustomDialog());

        loadData();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        String today = DateUtils.today();
        Executors.newSingleThreadExecutor().execute(() -> {
            currentUser = db.userDao().getUser();
            totalToday  = db.waterLogDao().getTotalWaterByDateSync(today);
            List<WaterLog> history = db.waterLogDao().getLogsByDateSync(today);

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                if (!isAdded()) return;
                updateUI(history);
            });
        });
    }

    private void updateUI(List<WaterLog> history) {
        int target = currentUser != null ? currentUser.targetWaterMl : 2000;

        tvWaterAmount.setText(totalToday + " ml");
        tvWaterTarget.setText("/ " + target + " ml");

        int pct = target > 0 ? Math.min(100, totalToday * 100 / target) : 0;
        tvWaterPercent.setText(pct + "%");
        progressWater.setMax(target);
        progressWater.setProgress(Math.min(totalToday, target));

        // Hiển thị lịch sử các lần uống
        llWaterHistory.removeAllViews();
        for (WaterLog log : history) {
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 8, 0, 8);

            TextView tvItem = new TextView(getContext());
            tvItem.setText("💧 " + log.amountMl + " ml  —  " + log.time);
            tvItem.setTextColor(0xFFB0BEC5);
            tvItem.setTextSize(14f);
            tvItem.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(tvItem);

            ImageButton btnDel = new ImageButton(getContext());
            btnDel.setImageResource(android.R.drawable.ic_menu_delete);
            btnDel.setBackground(null);
            btnDel.setColorFilter(0xFFEF5350);
            btnDel.setPadding(8, 0, 0, 0);
            btnDel.setOnClickListener(v -> {
                Executors.newSingleThreadExecutor().execute(() -> {
                    db.waterLogDao().delete(log);
                    requireActivity().runOnUiThread(this::loadData);
                });
            });
            row.addView(btnDel);
            llWaterHistory.addView(row);

            // Đường kẻ ngăn cách
            View divider = new View(getContext());
            divider.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 1));
            divider.setBackgroundColor(0x1FFFFFFF);
            llWaterHistory.addView(divider);
        }
    }

    private void addWater(int ml) {
        String today = DateUtils.today();
        WaterLog log = new WaterLog();
        log.amountMl = ml;
        log.date = today;
        log.time = DateUtils.currentTime();

        Executors.newSingleThreadExecutor().execute(() -> {
            db.waterLogDao().insert(log);
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                Toast.makeText(getContext(), "Đã thêm " + ml + " ml 💧", Toast.LENGTH_SHORT).show();
                loadData();
            });
        });
    }

    private void showCustomDialog() {
        EditText et = new EditText(requireContext());
        et.setHint("Nhập ml (ví dụ: 300)");
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        et.setPadding(40, 20, 40, 20);

        new android.app.AlertDialog.Builder(requireContext())
                .setTitle("💧 Thêm lượng nước")
                .setView(et)
                .setPositiveButton("Thêm", (d, w) -> {
                    try {
                        int ml = Integer.parseInt(et.getText().toString().trim());
                        if (ml > 0 && ml <= 2000) addWater(ml);
                        else Toast.makeText(getContext(), "Nhập từ 1 – 2000 ml", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Toast.makeText(getContext(), "Số không hợp lệ", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}
