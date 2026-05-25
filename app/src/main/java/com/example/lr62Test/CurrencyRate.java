package com.example.lr62Test;

public class CurrencyRate {
    private int currencyCodeA;
    private int currencyCodeB;
    private Double rateBuy;
    private Double rateSell;
    private long date;

    private Double rateCross;

    public int getCurrencyCodeA() {
        return currencyCodeA;
    }

    public Double getRateCross() {
        return rateCross;
    }

    public void setRateCross(Double rateCross) {
        this.rateCross = rateCross;
    }

    public void setCurrencyCodeA(int currencyCodeA) {
        this.currencyCodeA = currencyCodeA;
    }

    public int getCurrencyCodeB() {
        return currencyCodeB;
    }

    public void setCurrencyCodeB(int currencyCodeB) {
        this.currencyCodeB = currencyCodeB;
    }

    public Double getRateBuy() {
        return rateBuy;
    }

    public void setRateBuy(Double rateBuy) {
        this.rateBuy = rateBuy;
    }

    public Double getRateSell() {
        return rateSell;
    }

    public void setRateSell(Double rateSell) {
        this.rateSell = rateSell;
    }

    public long getDate() {
        return date;
    }

    public void setDate(long date) {
        this.date = date;
    }
}
