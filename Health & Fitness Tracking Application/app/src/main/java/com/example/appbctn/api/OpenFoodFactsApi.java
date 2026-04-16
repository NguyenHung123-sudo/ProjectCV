package com.example.appbctn.api;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface OpenFoodFactsApi {
    @GET("api/v0/product/{barcode}.json")
    Call<OpenFoodResponse> getProductByBarcode(@Path("barcode") String barcode);
}
