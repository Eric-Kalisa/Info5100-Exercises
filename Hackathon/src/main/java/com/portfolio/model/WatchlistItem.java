package com.portfolio.model;

public class WatchlistItem {
    private String id;
    private String ticker;
    private String name;
    private Double alertLow;
    private Double alertHigh;
    private String notes;

    public WatchlistItem() {}

    public WatchlistItem(String id, String ticker, String name,
                         Double alertLow, Double alertHigh, String notes) {
        this.id = id;
        this.ticker = ticker;
        this.name = name;
        this.alertLow = alertLow;
        this.alertHigh = alertHigh;
        this.notes = notes;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTicker() { return ticker; }
    public void setTicker(String ticker) { this.ticker = ticker; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Double getAlertLow() { return alertLow; }
    public void setAlertLow(Double alertLow) { this.alertLow = alertLow; }
    public Double getAlertHigh() { return alertHigh; }
    public void setAlertHigh(Double alertHigh) { this.alertHigh = alertHigh; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
