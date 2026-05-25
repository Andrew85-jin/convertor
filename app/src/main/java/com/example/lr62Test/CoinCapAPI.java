package com.example.lr62Test;

import java.util.Map;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface CoinCapAPI {
    @GET("api/v3/simple/price")
    Call<Map<String, Map<String, Double>>> getPrices(
            @Query("ids") String ids,
            @Query("vs_currencies") String vsCurrencies
    );
}