package com.example.appbctn.api;

import com.google.gson.annotations.SerializedName;

public class OpenFoodResponse {
    @SerializedName("status")
    public int status; // 1 if found

    @SerializedName("product")
    public Product product;

    public static class Product {
        @SerializedName("product_name")
        public String productName;

        @SerializedName("nutriments")
        public Nutriments nutriments;
    }

    public static class Nutriments {
        @SerializedName("energy-kcal_100g")
        public float energyKcal;

        @SerializedName("proteins_100g")
        public float proteins;

        @SerializedName("carbohydrates_100g")
        public float carbs;

        @SerializedName("fat_100g")
        public float fat;
    }
}
