package com.portfolio.view;

import com.portfolio.App;
import com.portfolio.model.HistoricalDay;
import com.portfolio.util.Fmt;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class WhatIfView extends BorderPane {

    // Form
    private final TextField tickerField  = darkField("");
    private final DatePicker startPicker = new DatePicker(LocalDate.now().minusYears(3));
    private final DatePicker endPicker   = new DatePicker(LocalDate.now());
    private final TextField amountField  = darkField("10000");
    private final CheckBox  benchCheck   = new CheckBox("Compare with S&P 500");
    private final Button    calcBtn      = new Button("▶ Calculate");
    private final Label     statusLabel  = new Label("");

    // Results
    private final Label endValueLabel  = resultVal("—");
    private final Label returnLabel    = resultVal("—");
    private final Label cagrLabel      = resultVal("—");
    private final Label vsSpyLabel     = resultVal("—");

    // Chart
    private final LineChart<String, Number> chart;

    public WhatIfView() {
        getStyleClass().add("content-root");
        setPadding(new Insets(24));

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis   yAxis = new NumberAxis();
        yAxis.setLabel("Value ($)");
        chart = new LineChart<>(xAxis, yAxis);
        chart.setAnimated(false);
        chart.setPrefHeight(320);
        chart.getStyleClass().add("chart-dark");

        setLeft(makeForm());
        setCenter(makeResults());
    }

    private VBox makeForm() {
        tickerField.setPromptText("e.g. AAPL");
        amountField.setPromptText("e.g. 10000");
        startPicker.getStyleClass().add("dark-date-picker");
        endPicker.getStyleClass().add("dark-date-picker");
        benchCheck.setSelected(true);
        benchCheck.getStyleClass().add("dark-check");

        calcBtn.getStyleClass().add("btn-primary");
        calcBtn.setMaxWidth(Double.MAX_VALUE);
        calcBtn.setOnAction(e -> calculate());

        statusLabel.getStyleClass().add("hint-label");
        statusLabel.setWrapText(true);

        GridPane grid = new GridPane();
        grid.setHgap(12); grid.setVgap(12);
        grid.getStyleClass().add("dialog-grid");
        formRow(grid, 0, "Ticker",        tickerField);
        formRow(grid, 1, "Start Date",    startPicker);
        formRow(grid, 2, "End Date",      endPicker);
        formRow(grid, 3, "Investment ($)", amountField);
        grid.add(benchCheck, 0, 4, 2, 1);

        VBox form = new VBox(16, grid, calcBtn, statusLabel);
        form.getStyleClass().add("card");
        form.setPadding(new Insets(20));
        form.setPrefWidth(280);
        form.setMaxWidth(300);
        BorderPane.setMargin(form, new Insets(0, 16, 0, 0));
        return form;
    }

    private VBox makeResults() {
        // Stat cards
        HBox stats = new HBox(12,
            resultCard("END VALUE",      endValueLabel),
            resultCard("TOTAL RETURN",   returnLabel),
            resultCard("CAGR",           cagrLabel),
            resultCard("VS S&P 500",     vsSpyLabel)
        );
        for (var n : stats.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);

        VBox chartCard = new VBox(chart);
        chartCard.getStyleClass().add("card");
        VBox.setVgrow(chartCard, Priority.ALWAYS);

        VBox right = new VBox(16, stats, chartCard);
        VBox.setVgrow(chartCard, Priority.ALWAYS);
        return right;
    }

    private void calculate() {
        String ticker = tickerField.getText().trim().toUpperCase();
        if (ticker.isEmpty()) { statusLabel.setText("Enter a ticker symbol."); return; }
        double investment;
        try { investment = Double.parseDouble(amountField.getText().trim()); }
        catch (NumberFormatException e) { statusLabel.setText("Invalid investment amount."); return; }

        LocalDate start = startPicker.getValue();
        LocalDate end   = endPicker.getValue();
        if (start == null || end == null || !end.isAfter(start)) {
            statusLabel.setText("End date must be after start date."); return;
        }

        calcBtn.setDisable(true);
        statusLabel.setText("Fetching historical data…");

        final double inv = investment;
        CompletableFuture.runAsync(() -> {
            try {
                List<HistoricalDay> tickerHist = App.api.getDailyHistory(ticker, true);
                List<HistoricalDay> spyHist    = benchCheck.isSelected()
                    ? App.api.getDailyHistory("SPY", true) : null;

                if (tickerHist == null || tickerHist.isEmpty()) {
                    Platform.runLater(() -> { statusLabel.setText("No data for " + ticker); calcBtn.setDisable(false); });
                    return;
                }

                String startStr = start.toString();
                String endStr   = end.toString();

                // Find nearest available start/end price
                HistoricalDay startDay = tickerHist.stream().filter(d -> d.getDate().compareTo(startStr) >= 0)
                    .findFirst().orElse(null);
                HistoricalDay endDay   = tickerHist.stream().filter(d -> d.getDate().compareTo(endStr) <= 0)
                    .reduce((a, b) -> b).orElse(null);

                if (startDay == null || endDay == null) {
                    Platform.runLater(() -> { statusLabel.setText("Date range out of available history."); calcBtn.setDisable(false); });
                    return;
                }

                double mult   = endDay.getClose() / startDay.getClose();
                double endVal = inv * mult;
                double ret    = (mult - 1) * 100;
                double years  = (end.toEpochDay() - start.toEpochDay()) / 365.25;
                double cagr   = years > 0.01 ? (Math.pow(mult, 1.0 / years) - 1) * 100 : 0;

                // Spy comparison
                Double spyReturn = null;
                List<HistoricalDay> spySlice = null;
                if (spyHist != null) {
                    HistoricalDay spyStart = spyHist.stream().filter(d -> d.getDate().compareTo(startStr) >= 0)
                        .findFirst().orElse(null);
                    HistoricalDay spyEnd   = spyHist.stream().filter(d -> d.getDate().compareTo(endStr) <= 0)
                        .reduce((a, b) -> b).orElse(null);
                    if (spyStart != null && spyEnd != null) {
                        spyReturn = (spyEnd.getClose() / spyStart.getClose() - 1) * 100;
                        spySlice  = spyHist.stream()
                            .filter(d -> d.getDate().compareTo(startDay.getDate()) >= 0
                                      && d.getDate().compareTo(endDay.getDate()) <= 0)
                            .collect(Collectors.toList());
                    }
                }

                // Chart slice
                List<HistoricalDay> slice = tickerHist.stream()
                    .filter(d -> d.getDate().compareTo(startDay.getDate()) >= 0
                              && d.getDate().compareTo(endDay.getDate()) <= 0)
                    .collect(Collectors.toList());

                final Double finalSpyReturn = spyReturn;
                final List<HistoricalDay> finalSpySlice = spySlice;

                Platform.runLater(() -> {
                    endValueLabel.setText(Fmt.currency(endVal));
                    returnLabel.setText(Fmt.pct(ret));
                    returnLabel.getStyleClass().setAll("stat-val", Fmt.gainStyle(ret));
                    cagrLabel.setText(Fmt.pct(cagr));
                    cagrLabel.getStyleClass().setAll("stat-val", Fmt.gainStyle(cagr));

                    if (finalSpyReturn != null) {
                        double diff = ret - finalSpyReturn;
                        vsSpyLabel.setText(Fmt.pct(diff) + " vs SPY");
                        vsSpyLabel.getStyleClass().setAll("stat-val", Fmt.gainStyle(diff));
                    } else {
                        vsSpyLabel.setText("—");
                    }

                    renderChart(ticker, slice, inv, startDay, finalSpySlice);
                    statusLabel.setText(String.format("%s → %s | %s invested", startDay.getDate(), endDay.getDate(), Fmt.currency(inv)));
                    calcBtn.setDisable(false);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    statusLabel.setText("Error: " + ex.getMessage());
                    calcBtn.setDisable(false);
                });
            }
        });
    }

    @SuppressWarnings("unchecked")
    private void renderChart(String ticker, List<HistoricalDay> slice, double investment,
                             HistoricalDay startDay, List<HistoricalDay> spySlice) {
        chart.getData().clear();
        double basePrice = startDay.getClose();

        XYChart.Series<String, Number> tickerSeries = new XYChart.Series<>();
        tickerSeries.setName(ticker + " investment");
        int step = Math.max(1, slice.size() / 80);
        for (int i = 0; i < slice.size(); i += step) {
            HistoricalDay d = slice.get(i);
            double val = investment * (d.getClose() / basePrice);
            tickerSeries.getData().add(new XYChart.Data<>(d.getDate(), val));
        }
        chart.getData().add(tickerSeries);

        if (spySlice != null && !spySlice.isEmpty()) {
            double spyBase = spySlice.get(0).getClose();
            XYChart.Series<String, Number> spySeries = new XYChart.Series<>();
            spySeries.setName("S&P 500 (same investment)");
            int spyStep = Math.max(1, spySlice.size() / 80);
            for (int i = 0; i < spySlice.size(); i += spyStep) {
                HistoricalDay d = spySlice.get(i);
                double val = investment * (d.getClose() / spyBase);
                spySeries.getData().add(new XYChart.Data<>(d.getDate(), val));
            }
            chart.getData().add(spySeries);
        }
    }

    private VBox resultCard(String label, Label val) {
        VBox card = new VBox(6);
        card.getStyleClass().add("stat-card");
        card.setPadding(new Insets(16));
        Label lbl = new Label(label); lbl.getStyleClass().add("stat-label");
        card.getChildren().addAll(lbl, val);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private static Label resultVal(String text) {
        Label l = new Label(text); l.getStyleClass().add("stat-val"); return l;
    }

    private static TextField darkField(String text) {
        TextField f = new TextField(text); f.getStyleClass().add("dark-field"); return f;
    }

    private void formRow(GridPane grid, int row, String label, javafx.scene.Node node) {
        Label lbl = new Label(label); lbl.getStyleClass().add("form-label");
        grid.add(lbl, 0, row); grid.add(node, 1, row);
        GridPane.setHgrow(node, Priority.ALWAYS);
        if (node instanceof Region r) r.setMaxWidth(Double.MAX_VALUE);
    }
}
