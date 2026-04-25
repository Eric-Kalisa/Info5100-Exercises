package com.portfolio.view;

import com.portfolio.App;
import com.portfolio.model.Holding;
import com.portfolio.model.HistoricalDay;
import com.portfolio.service.AlphaVantageService;
import com.portfolio.service.PortfolioService;
import com.portfolio.util.Fmt;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class AnalyticsView extends ScrollPane {

    private final Label cagrLabel     = statVal("—");
    private final Label volLabel      = statVal("—");
    private final Label sharpeLabel   = statVal("—");
    private final Label holdingsLabel = statVal("0");
    private final PieChart sectorChart = new PieChart();
    private final BarChart<String, Number> perfBar;
    private final LineChart<String, Number> benchLine;
    private final Label benchStatus   = new Label("Click 'Load Benchmark' to fetch historical comparison.");

    private Button loadBenchBtn;

    @SuppressWarnings("unchecked")
    public AnalyticsView() {
        // Bar chart
        CategoryAxis bx = new CategoryAxis(); NumberAxis by = new NumberAxis();
        by.setLabel("Return %");
        perfBar = new BarChart<>(bx, by);
        perfBar.setLegendVisible(false); perfBar.setAnimated(false);
        perfBar.setPrefHeight(250); perfBar.getStyleClass().add("chart-dark");

        // Line chart
        CategoryAxis lx = new CategoryAxis(); NumberAxis ly = new NumberAxis();
        ly.setLabel("Index (base=100)");
        benchLine = new LineChart<>(lx, ly);
        benchLine.setAnimated(false); benchLine.setPrefHeight(320);
        benchLine.getStyleClass().add("chart-dark");

        VBox root = new VBox(20);
        root.setPadding(new Insets(24));
        root.getStyleClass().add("content-root");

        root.getChildren().addAll(
            makeStatsRow(),
            makeChartsRow(),
            makeBenchSection()
        );

        setContent(root);
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        getStyleClass().add("scroll-transparent");
    }

    private HBox makeStatsRow() {
        HBox row = new HBox(16);
        row.getChildren().addAll(
            statCard("PORTFOLIO CAGR", cagrLabel),
            statCard("ANNUALIZED VOLATILITY", volLabel),
            statCard("SHARPE RATIO (est.)", sharpeLabel),
            statCard("HOLDINGS", holdingsLabel)
        );
        for (var n : row.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);
        return row;
    }

    private HBox makeChartsRow() {
        sectorChart.setTitle("Sector Allocation");
        sectorChart.setAnimated(false); sectorChart.setLabelsVisible(true);
        sectorChart.setPrefHeight(280); sectorChart.getStyleClass().add("chart-dark");
        VBox sectorCard = card(sectorChart);

        perfBar.setTitle("Return % by Holding");
        VBox perfCard = card(perfBar);

        HBox row = new HBox(16, sectorCard, perfCard);
        HBox.setHgrow(sectorCard, Priority.ALWAYS);
        HBox.setHgrow(perfCard,   Priority.ALWAYS);
        return row;
    }

    private VBox makeBenchSection() {
        loadBenchBtn = new Button("⟳ Load Portfolio vs S&P 500");
        loadBenchBtn.getStyleClass().add("btn-primary");
        loadBenchBtn.setOnAction(e -> loadBenchmark());

        benchStatus.getStyleClass().add("hint-label");

        VBox card = new VBox(12);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(16));

        Label title = new Label("Portfolio vs S&P 500 (indexed to 100)");
        title.getStyleClass().add("card-title");

        HBox toolbar = new HBox(12, loadBenchBtn, benchStatus);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(title, toolbar, benchLine);
        return card;
    }

    // ─── Refresh ─────────────────────────────────────────────────────────────

    public void refresh() {
        PortfolioService.Summary s = App.portfolio.summary();
        holdingsLabel.setText(String.valueOf(s.count()));

        Double cagr = App.portfolio.portfolioCAGR();
        cagrLabel.setText(cagr != null ? Fmt.pct(cagr) : "—");
        if (cagr != null) cagrLabel.getStyleClass().setAll("stat-val", Fmt.gainStyle(cagr));

        refreshSector();
        refreshPerfBar();
        // Volatility and Sharpe require historical data — computed in loadBenchmark
    }

    private void refreshSector() {
        sectorChart.getData().clear();
        App.portfolio.sectorAllocation().forEach(sl ->
            sectorChart.getData().add(new PieChart.Data(
                sl.sector() + " " + String.format("%.1f%%", sl.pct()), sl.value())));
    }

    private void refreshPerfBar() {
        perfBar.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        App.portfolio.calcAll()
            .stream().sorted((a, b) -> Double.compare(b.gainLossPct(), a.gainLossPct()))
            .forEach(r -> series.getData().add(
                new XYChart.Data<>(r.holding().getTicker(), r.gainLossPct())));
        perfBar.getData().add(series);
        for (var bar : series.getData()) {
            double v = bar.getYValue().doubleValue();
            if (bar.getNode() != null)
                bar.getNode().setStyle("-fx-bar-fill: " + (v >= 0 ? "#22c55e" : "#ef4444") + ";");
        }
    }

    private void loadBenchmark() {
        List<Holding> holdings = App.portfolio.getHoldings();
        if (holdings.isEmpty()) { benchStatus.setText("Add holdings first."); return; }

        loadBenchBtn.setDisable(true);
        benchStatus.setText("Fetching historical data… (may take a moment due to rate limits)");

        CompletableFuture.runAsync(() -> {
            try {
                Map<String, List<HistoricalDay>> histMap = new LinkedHashMap<>();
                for (Holding h : holdings) {
                    try {
                        List<HistoricalDay> hist = App.api.getDailyHistory(h.getTicker(), false);
                        histMap.put(h.getTicker(), hist);
                    } catch (com.portfolio.service.AlphaVantageService.RateLimitException e) {
                        Platform.runLater(() -> benchStatus.setText("Rate limit — showing partial data."));
                        break;
                    }
                }

                List<HistoricalDay> spyHist = null;
                try { spyHist = App.api.getDailyHistory("SPY", false); }
                catch (Exception ignored) {}

                final List<HistoricalDay> spyFinal = spyHist;

                // Compute volatility from SPY or first holding
                List<Double> closes = histMap.values().stream().filter(Objects::nonNull)
                    .findFirst().map(h -> h.stream().map(HistoricalDay::getClose).collect(Collectors.toList()))
                    .orElse(null);
                Double vol = App.portfolio.annualizedVolatility(closes);

                PortfolioService.HistorySeries portSeries = App.portfolio.buildPortfolioIndexSeries(holdings, histMap);
                PortfolioService.HistorySeries spySeries  = spyFinal != null
                    ? PortfolioService.normalize(spyFinal) : null;

                Double cagr = App.portfolio.portfolioCAGR();
                double annReturn = cagr != null ? cagr : 0;
                Double sharpe = vol != null && vol > 0 ? (annReturn - 4.5) / vol : null;

                Platform.runLater(() -> {
                    if (vol != null)    { volLabel.setText(String.format("%.2f%%", vol)); }
                    if (sharpe != null) { sharpeLabel.setText(String.format("%.2f", sharpe)); }

                    renderBenchLine(portSeries, spySeries);
                    loadBenchBtn.setDisable(false);
                    benchStatus.setText("Updated — portfolio index vs SPY (both normalized to 100 at first date).");
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    benchStatus.setText("Error: " + ex.getMessage());
                    loadBenchBtn.setDisable(false);
                });
            }
        });
    }

    private void renderBenchLine(PortfolioService.HistorySeries portSeries,
                                 PortfolioService.HistorySeries spySeries) {
        benchLine.getData().clear();

        XYChart.Series<String, Number> portData = new XYChart.Series<>();
        portData.setName("Portfolio");
        // Downsample to ~80 points
        int step = Math.max(1, portSeries.dates().size() / 80);
        for (int i = 0; i < portSeries.dates().size(); i += step) {
            portData.getData().add(new XYChart.Data<>(portSeries.dates().get(i), portSeries.values().get(i)));
        }
        benchLine.getData().add(portData);

        if (spySeries != null && !spySeries.dates().isEmpty()) {
            XYChart.Series<String, Number> spyData = new XYChart.Series<>();
            spyData.setName("S&P 500 (SPY)");
            int spyStep = Math.max(1, spySeries.dates().size() / 80);
            for (int i = 0; i < spySeries.dates().size(); i += spyStep) {
                spyData.getData().add(new XYChart.Data<>(spySeries.dates().get(i), spySeries.values().get(i)));
            }
            benchLine.getData().add(spyData);
        }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private VBox statCard(String title, Label val) {
        VBox card = new VBox(6);
        card.getStyleClass().add("stat-card");
        card.setPadding(new Insets(16));
        Label lbl = new Label(title); lbl.getStyleClass().add("stat-label");
        card.getChildren().addAll(lbl, val);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private VBox card(javafx.scene.Node content) {
        VBox card = new VBox(0, content); card.getStyleClass().add("card"); return card;
    }

    private static Label statVal(String text) {
        Label l = new Label(text); l.getStyleClass().add("stat-val"); return l;
    }

}
