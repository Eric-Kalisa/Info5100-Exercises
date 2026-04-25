package com.portfolio.model;

import java.time.LocalDate;

public class Holding {
    private String id;
    private String ticker;
    private String name;
    private double shares;
    private double purchasePrice;
    private LocalDate purchaseDate;
    private String sector;
    private String notes;

    public Holding() {}

    public Holding(String id, String ticker, String name, double shares,
                   double purchasePrice, LocalDate purchaseDate, String sector, String notes) {
        this.id = id;
        this.ticker = ticker;
        this.name = name;
        this.shares = shares;
        this.purchasePrice = purchasePrice;
        this.purchaseDate = purchaseDate;
        this.sector = sector;
        this.notes = notes;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTicker() { return ticker; }
    public void setTicker(String ticker) { this.ticker = ticker; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getShares() { return shares; }
    public void setShares(double shares) { this.shares = shares; }
    public double getPurchasePrice() { return purchasePrice; }
    public void setPurchasePrice(double purchasePrice) { this.purchasePrice = purchasePrice; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }
    public String getSector() { return sector; }
    public void setSector(String sector) { this.sector = sector; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public double getCostBasis() { return shares * purchasePrice; }
}
