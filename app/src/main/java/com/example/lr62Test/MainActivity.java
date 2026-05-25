package com.example.lr62Test;


import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.appcompat.widget.Toolbar;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private EditText editText;
    private TextView tvResult;
    private TextView tvRate;
    private Spinner spinnerFrom;
    private Spinner spinnerTo;
    private RadioGroup radioGroup;
    private Button btnConvert;
    private Button LogOut;
    private Toolbar toolbar;


    private Map<String, Double> ratesBuy = new HashMap<>();
    private Map<String, Double> ratesSell = new HashMap<>();


    private boolean ratesLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });



        initViews();
        setSupportActionBar(toolbar);

        setupSpinners();
        setupListeners();
        loadRates();
        setUserName();
    }

    private void setupListeners() {
        btnConvert.setOnClickListener(v -> convert());

        LogOut.setOnClickListener(v -> LogOut());

        radioGroup.setOnCheckedChangeListener((group, checkedId) -> updateRate());

        spinnerFrom.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, android.view.View v, int i, long id) { updateRate(); }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        spinnerTo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, android.view.View v, int i, long id) { updateRate(); }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
    }
    private void loadRates() {
        MonobankApi api = RetrofitClient.getInstance().create(MonobankApi.class);
        CoinCapAPI coinAPI = RetrofitClientCoinCap.getInstance().create(CoinCapAPI.class);

        api.getCurrency().enqueue(new Callback<List<CurrencyRate>>() {
            @Override
            public void onResponse(Call<List<CurrencyRate>> call, Response<List<CurrencyRate>> response) {
                if (response.isSuccessful() && response.body() != null) {

                    for (CurrencyRate rate : response.body()) {
                        if (rate.getCurrencyCodeA() == 840 && rate.getCurrencyCodeB() == 980) {
                            ratesBuy.put("USD", rate.getRateBuy());
                            ratesSell.put("USD", rate.getRateSell());
                        }
                        if (rate.getCurrencyCodeA() == 978 && rate.getCurrencyCodeB() == 980) {
                            ratesBuy.put("EUR", rate.getRateBuy());
                            ratesSell.put("EUR", rate.getRateSell());
                        }
                        if (rate.getCurrencyCodeA() == 826 && rate.getCurrencyCodeB() == 980) {
                            double cross = rate.getRateCross();
                            ratesBuy.put("GBP", cross);
                            ratesSell.put("GBP", cross);
                        }
                        if (rate.getCurrencyCodeA() == 985 && rate.getCurrencyCodeB() == 980) {
                            double cross = rate.getRateCross();
                            ratesBuy.put("PLN", cross);
                            ratesSell.put("PLN", cross);
                        }
                    }

                    ratesBuy.put("UAH", 1.0);
                    ratesSell.put("UAH", 1.0);

                    ratesLoaded = true;
                    updateRate();
                    loadCryptoRates(coinAPI);

                }
            }

            @Override
            public void onFailure(Call<List<CurrencyRate>> call, Throwable t) {
                Toast.makeText(MainActivity.this, "Помилка завантаження валют", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadCryptoRates(CoinCapAPI coinAPI) {
        Double usdUah = ratesBuy.get("USD");
        if (usdUah == null) return;

        coinAPI.getPrices("bitcoin", "usd").enqueue(new Callback<Map<String, Map<String, Double>>>() {
            @Override
            public void onResponse(Call<Map<String, Map<String, Double>>> call, Response<Map<String, Map<String, Double>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Double btcUsd = response.body().get("bitcoin").get("usd");
                    if (btcUsd != null) {
                        double btcUah = btcUsd * usdUah;
                        ratesBuy.put("BTC", btcUah);
                        ratesSell.put("BTC", btcUah);
                    }
                }
                loadEth(coinAPI, usdUah);
            }

            @Override
            public void onFailure(Call<Map<String, Map<String, Double>>> call, Throwable t) {
                Toast.makeText(MainActivity.this, "Помилка завантаження BTC", Toast.LENGTH_SHORT).show();
                loadEth(coinAPI, usdUah);
            }
        });
    }

    private void loadEth(CoinCapAPI coinAPI, double usdUah) {
        coinAPI.getPrices("ethereum", "usd").enqueue(new Callback<Map<String, Map<String, Double>>>() {
            @Override
            public void onResponse(Call<Map<String, Map<String, Double>>> call, Response<Map<String, Map<String, Double>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Double ethUsd = response.body().get("ethereum").get("usd");
                    if (ethUsd != null) {
                        double ethUah = ethUsd * usdUah;
                        ratesBuy.put("ETH", ethUah);
                        ratesSell.put("ETH", ethUah);
                    }
                }
                ratesLoaded = true;
                runOnUiThread(() -> updateRate());
            }

            @Override
            public void onFailure(Call<Map<String, Map<String, Double>>> call, Throwable t) {
                Toast.makeText(MainActivity.this, "Помилка завантаження ETH", Toast.LENGTH_SHORT).show();
                ratesLoaded = true;
                runOnUiThread(() -> updateRate());
            }
        });
    }

    private Map<String, Double> getSelectedRates() {
        int id = radioGroup.getCheckedRadioButtonId();
        if (id == R.id.radioButton3) return ratesSell;
        return ratesBuy;
    }

    private void updateRate() {
        if (!ratesLoaded) return;

        String from = spinnerFrom.getSelectedItem().toString();
        String to = spinnerTo.getSelectedItem().toString();
        Map<String, Double> rates = getSelectedRates();

        Double rFrom = rates.get(from);
        Double rTo = rates.get(to);

        if (rFrom != null && rTo != null) {
            double exchangeRate = rFrom / rTo;
            tvRate.setText(String.format("Курс %s → %s: %.2f", from, to, exchangeRate));
        }
    }

    private void convert() {
        if (!ratesLoaded) {
            tvResult.setText("Курси ще завантажуються...");
            return;
        }

        String input = editText.getText().toString();
        if (input.isEmpty()) {
            tvResult.setText("Введіть суму");
            return;
        }

        double amount = Double.parseDouble(input);
        String from = spinnerFrom.getSelectedItem().toString();
        String to = spinnerTo.getSelectedItem().toString();
        Map<String, Double> rates = getSelectedRates();

        Double rFrom = rates.get(from);
        Double rTo = rates.get(to);

        if (rFrom == null || rTo == null) {
            tvResult.setText("Курс недоступний");
            return;
        }

        double result = amount * rFrom / rTo;
        tvResult.setText(String.format("%.2f %s = %.2f %s", amount, from, result, to));
    }
    private void setupSpinners() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.currencies,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        spinnerFrom.setAdapter(adapter);
        spinnerTo.setAdapter(adapter);
    }

    public void LogOut (){
        FirebaseAuth.getInstance().signOut();

        GoogleSignInClient googleSignInClient = GoogleSignIn.getClient(
                this,
                new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build()
        );

        googleSignInClient.signOut();
        Toast.makeText(this, "Ви вийшли з аккаунтку", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(this, LoginActivity.class);
        startActivity(intent);
        finish();
    }

    private void setUserName() {
        toolbar.post(() -> {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

            if (user != null && user.getDisplayName() != null) {
                toolbar.setTitle("Привіт " + user.getDisplayName());
            } else {
                toolbar.setTitle("Привіт, користувач");
            }
        });
    }

    private void initViews() {
        editText = findViewById(R.id.editTextText);
        tvResult = findViewById(R.id.tvResult);
        tvRate = findViewById(R.id.textView5);
        spinnerFrom = findViewById(R.id.spinner);
        spinnerTo = findViewById(R.id.spinner2);
        radioGroup = findViewById(R.id.radioGroup);
        btnConvert = findViewById(R.id.btnConvert);
        LogOut = findViewById(R.id.LogOut);
        toolbar = findViewById(R.id.toolbar);
    }
}