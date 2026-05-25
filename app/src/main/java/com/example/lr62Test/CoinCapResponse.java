package com.example.lr62Test;

public class CoinCapResponse {
    private String symbol;
    private String price;

    public String getSymbol() { return symbol; }
    public String getPrice() { return price; }

    public double getPriceDouble() {
        try {
            return Double.parseDouble(price);
        } catch (Exception e) {
            return 0.0;
        }
    }
}