package com.example.lr62Test;
import retrofit2.Call;
import retrofit2.http.GET;
import java.util.List;

public interface MonobankApi {

    @GET("bank/currency")
    Call<List<CurrencyRate>> getCurrency();
}