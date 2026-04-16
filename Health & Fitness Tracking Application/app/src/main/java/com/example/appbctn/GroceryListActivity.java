package com.example.appbctn;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.CheckBox;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.appbctn.utils.MealPlanEngine;
import com.example.appbctn.utils.MealPlanEngine.GroceryItem;

import java.util.ArrayList;
import java.util.List;

public class GroceryListActivity extends AppCompatActivity {

    private RecyclerView rvGrocery;
    private GroceryAdapter adapter;
    private List<GroceryItem> groceryList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_grocery_list);

        ImageView btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        rvGrocery = findViewById(R.id.rv_grocery_list);
        rvGrocery.setLayoutManager(new LinearLayoutManager(this));

        // TODO: In a real app, you would pass the generated weekly plan here
        // For demonstration, we simply generate a mock plan or show empty.
        // We will fetch the data from Intent or ViewModel.
        // List<MealPlanEngine.DailyPlan> plan = getIntent().getSerializableExtra("plan");
        // groceryList = MealPlanEngine.generateSmartGroceryList(plan);
        
        adapter = new GroceryAdapter(groceryList);
        rvGrocery.setAdapter(adapter);
    }

    public void setGroceryData(List<GroceryItem> data) {
        this.groceryList.clear();
        this.groceryList.addAll(data);
        adapter.notifyDataSetChanged();
    }

    class GroceryAdapter extends RecyclerView.Adapter<GroceryAdapter.ViewHolder> {
        private List<GroceryItem> items;

        public GroceryAdapter(List<GroceryItem> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_grocery, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            GroceryItem item = items.get(position);
            holder.tvName.setText(item.name);
            holder.tvCategory.setText(item.category != null ? item.category : "Nguyên liệu");
            holder.tvQuantity.setText("x" + item.quantity);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvCategory, tvQuantity;
            CheckBox cbBought;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tv_item_name);
                tvCategory = itemView.findViewById(R.id.tv_item_category);
                tvQuantity = itemView.findViewById(R.id.tv_item_quantity);
                cbBought = itemView.findViewById(R.id.cb_bought);
            }
        }
    }
}
