package com.portfolio.model;

public class Quote {
    private String symbol;
    private double price;
    private double change;
    private double changePct;
    private long volume;
    private String latestDay;
    private boolean fromCache;
    private boolean stale;

    public Quote() {}

    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public double getChange() { return change; }
    public void setChange(double change) { this.change = change; }
    public double getChangePct() { return changePct; }
    public void setChangePct(double changePct) { this.changePct = changePct; }
    public long getVolume() { return volume; }
    public void setVolume(long volume) { this.volume = volume; }
    public String getLatestDay() { return latestDay; }
    public void setLatestDay(String latestDay) { this.latestDay = latestDay; }
    public boolean isFromCache() { return fromCache; }
    public void setFromCache(boolean fromCache) { this.fromCache = fromCache; }
    public boolean isStale() { return stale; }
    public void setStale(boolean stale) { this.stale = stale; }
}
