package com.portfolio.view;

import com.portfolio.App;
import com.portfolio.model.Quote;
import com.portfolio.service.PortfolioService.*;
import com.portfolio.util.Fmt;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Text;

import java.util.List;

public class DashboardView extends ScrollPane {

    private final Label valLabel    = makeStatVal("$0.00");
    private final Label costLabel   = makeStatVal("$0.00");
    private final Label glLabel     = makeStatVal("$0.00");
    private final Label dayLabel    = makeStatVal("$0.00");
    private final Label glPctLabel  = new Label("0.00%");
    private final PieChart sectorChart = new PieChart();
    private final BarChart<String, Number> barChart;
    private final VBox holdingsBox = new VBox(0);

    @SuppressWarnings("unchecked")
    public DashboardView() {
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis   yAxis = new NumberAxis();
        barChart = new BarChart<>(xAxis, yAxis);
        barChart.setTitle(null);
        barChart.setLegendVisible(false);
        barChart.setAnimated(false);
        barChart.getStyleClass().add("chart-dark");

        VBox root = new VBox(20);
        root.setPadding(new Insets(24));
        root.getStyleClass().add("content-root");

        root.getChildren().addAll(
            makeSummaryRow(),
            makeChartsRow(),
            makeHoldingsCard()
        );

        setContent(root);
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        getStyleClass().add("scroll-transparent");
    }

    // ─── Build UI ─────────────────────────────────────────────────────────────

    private HBox makeSummaryRow() {
        HBox row = new HBox(16);
        row.getChildren().addAll(
            makeStatCard("PORTFOLIO VALUE", valLabel, null),
            makeStatCard("TOTAL COST",      costLabel, null),
            makeStatCard("TOTAL RETURN",    glLabel,   glPctLabel),
            makeStatCard("DAY P/L",         dayLabel,  null)
        );
        HBox.setHgrow(row.getChildren().get(0), Priority.ALWAYS);
        for (var n : row.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);
        return row;
    }

    private VBox makeStatCard(String label, Label valueLabel, Label subLabel) {
        VBox card = new VBox(6);
        card.getStyleClass().add("stat-card");
        card.setPadding(new Insets(16));
        Label lbl = new Label(label);
        lbl.getStyleClass().add("stat-label");
        card.getChildren().addAll(lbl, valueLabel);
        if (subLabel != null) { subLabel.getStyleClass().add("stat-sub"); card.getChildren().add(subLabel); }
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private HBox makeChartsRow() {
        sectorChart.setTitle("Sector Allocation");
        sectorChart.setAnimated(false);
        sectorChart.setLabelsVisible(true);
        sectorChart.setPrefHeight(280);
        sectorChart.getStyleClass().add("chart-dark");

        VBox sectorCard = new VBox(8);
        sectorCard.getStyleClass().add("card");
        sectorCard.setPadding(new Insets(16));
        sectorCard.getChildren().add(sectorChart);
        HBox.setHgrow(sectorCard, Priority.ALWAYS);

        barChart.setTitle("Gain / Loss by Holding");
        barChart.setPrefHeight(280);
        CategoryAxis xAxis = (CategoryAxis) barChart.getXAxis();
        xAxis.setLabel(null);
        barChart.getYAxis().setLabel("$");

        VBox barCard = new VBox(8);
        barCard.getStyleClass().add("card");
        barCard.setPadding(new Insets(16));
        barCard.getChildren().add(barChart);
        HBox.setHgrow(barCard, Priority.ALWAYS);

        HBox row = new HBox(16, sectorCard, barCard);
        return row;
    }

    private VBox makeHoldingsCard() {
        VBox card = new VBox(0);
        card.getStyleClass().add("card");

        HBox header = new HBox();
        header.setPadding(new Insets(14, 16, 14, 16));
        Label title = new Label("Holdings");
        title.getStyleClass().add("card-title");
        header.getChildren().add(title);

        Separator sep = new Separator();

        holdingsBox.getStyleClass().add("table-body");
        card.getChildren().addAll(header, sep, holdingsBox);
        return card;
    }

    // ─── Refresh ─────────────────────────────────────────────────────────────

    public void refresh() {
        Summary s = App.portfolio.summary();

        valLabel.setText(Fmt.currency(s.totalValue()));
        costLabel.setText(Fmt.currency(s.totalCost()));

        glLabel.setText(Fmt.currency(s.gainLoss()));
        glLabel.getStyleClass().setAll("stat-val", Fmt.gainStyle(s.gainLoss()));
        glPctLabel.setText(Fmt.pct(s.gainLossPct()));
        glPctLabel.getStyleClass().setAll("stat-sub", Fmt.gainStyle(s.gainLoss()));

        dayLabel.setText(Fmt.currency(s.dayChange()));
        dayLabel.getStyleClass().setAll("stat-val", Fmt.gainStyle(s.dayChange()));

        refreshSectorChart();
        refreshBarChart();
        refreshHoldingsTable();
    }

    private void refreshSectorChart() {
        sectorChart.getData().clear();
        List<SectorSlice> slices = App.portfolio.sectorAllocation();
        for (SectorSlice sl : slices) {
            PieChart.Data d = new PieChart.Data(
                sl.sector() + " " + String.format("%.1f%%", sl.pct()),
                sl.value()
            );
            sectorChart.getData().add(d);
        }
    }

    private void refreshBarChart() {
        barChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        List<HoldingRow> rows = App.portfolio.calcAll();
        rows.sort((a, b) -> Double.compare(b.gainLoss(), a.gainLoss()));
        for (HoldingRow r : rows) {
            XYChart.Data<String, Number> bar = new XYChart.Data<>(r.holding().getTicker(), r.gainLoss());
            series.getData().add(bar);
        }
        barChart.getData().add(series);
        // Color bars after adding
        for (XYChart.Data<String, Number> bar : series.getData()) {
            double val = bar.getYValue().doubleValue();
            if (bar.getNode() != null) {
                bar.getNode().setStyle("-fx-bar-fill: " + (val >= 0 ? "#22c55e" : "#ef4444") + ";");
            }
        }
    }

    private void refreshHoldingsTable() {
        holdingsBox.getChildren().clear();
        List<HoldingRow> rows = App.portfolio.calcAll();
        if (rows.isEmpty()) {
            Label empty = new Label("No holdings — add your first position in the Holdings tab.");
            empty.getStyleClass().add("empty-label");
            empty.setPadding(new Insets(32));
            holdingsBox.getChildren().add(empty);
            return;
        }

        // Header row
        holdingsBox.getChildren().add(makeTableHeader("TICKER", "SHARES", "BUY @", "NOW @", "VALUE", "RETURN"));

        for (HoldingRow r : rows) {
            HBox row = new HBox(0);
            row.getStyleClass().add("table-row");

            row.getChildren().addAll(
                tableCell(r.holding().getTicker(), "ticker-cell", true),
                tableCell(Fmt.shares(r.holding().getShares()), "num-cell", false),
                tableCell(Fmt.currency(r.holding().getPurchasePrice()), "num-cell", false),
                tableCell(r.priceAvail() ? Fmt.currency(r.currentPrice()) : "—", "num-cell", false),
                tableCell(Fmt.currency(r.currentValue()), "num-cell", false),
                makeGainCell(r.gainLoss(), r.gainLossPct())
            );
            holdingsBox.getChildren().add(row);
        }
    }

    private HBox makeTableHeader(String... cols) {
        HBox row = new HBox(0);
        row.getStyleClass().add("table-header");
        for (String col : cols) {
            Label lbl = new Label(col);
            lbl.getStyleClass().add("th-cell");
            HBox.setHgrow(lbl, Priority.ALWAYS);
            lbl.setMaxWidth(Double.MAX_VALUE);
            row.getChildren().add(lbl);
        }
        return row;
    }

    private Label tableCell(String text, String style, boolean bold) {
        Label lbl = new Label(text);
        lbl.getStyleClass().addAll("td-cell", style);
        if (bold) lbl.getStyleClass().add("bold");
        HBox.setHgrow(lbl, Priority.ALWAYS);
        lbl.setMaxWidth(Double.MAX_VALUE);
        return lbl;
    }

    private VBox makeGainCell(double gl, double glPct) {
        VBox box = new VBox(2);
        box.getStyleClass().add("td-cell");
        Label main = new Label(Fmt.currency(gl));
        main.getStyleClass().addAll("bold", Fmt.gainStyle(gl));
        Label sub  = new Label(Fmt.pct(glPct));
        sub.getStyleClass().addAll("small-text", Fmt.gainStyle(gl));
        box.getChildren().addAll(main, sub);
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    private static Label makeStatVal(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("stat-val");
        return l;
    }
}
