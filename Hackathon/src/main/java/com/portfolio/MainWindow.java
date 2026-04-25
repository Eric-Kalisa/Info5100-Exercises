package com.portfolio;

import com.portfolio.service.PortfolioService;
import com.portfolio.util.Fmt;
import com.portfolio.view.*;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class MainWindow {

    // Views
    private DashboardView  dashView;
    private HoldingsView   holdingsView;
    private WatchlistView  watchlistView;
    private AnalyticsView  analyticsView;
    private WhatIfView     whatIfView;

    // Header labels
    private final Label headerValue  = new Label("$0.00");
    private final Label headerGL     = new Label("$0.00");
    private final Label headerDay    = new Label("$0.00");
    private final Label refreshLabel = new Label("Not refreshed");
    private final Label onlineLabel  = new Label("●");

    // Current active toggle
    private ToggleButton activeBtn;
    private StackPane contentStack;

    public BorderPane build() {
        dashView      = new DashboardView();
        holdingsView  = new HoldingsView();
        watchlistView = new WatchlistView();
        analyticsView = new AnalyticsView();
        whatIfView    = new WhatIfView();

        contentStack = new StackPane(dashView, holdingsView, watchlistView, analyticsView, whatIfView);
        // Only dashboard visible initially
        holdingsView.setVisible(false);
        watchlistView.setVisible(false);
        analyticsView.setVisible(false);
        whatIfView.setVisible(false);

        BorderPane root = new BorderPane();
        root.setLeft(buildSidebar());
        root.setTop(buildHeader());
        root.setCenter(contentStack);
        return root;
    }

    // ─── Sidebar ──────────────────────────────────────────────────────────────

    private VBox buildSidebar() {
        VBox sidebar = new VBox(0);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(220);

        // Logo
        Label logo = new Label("📈 PortfolioIQ");
        logo.getStyleClass().add("app-logo");
        logo.setPadding(new Insets(24, 20, 24, 20));

        Separator sep1 = new Separator();

        ToggleGroup group = new ToggleGroup();
        ToggleButton btnDash      = navBtn("⊞  Dashboard",  group);
        ToggleButton btnHoldings  = navBtn("⊙  Holdings",   group);
        ToggleButton btnWatchlist = navBtn("◎  Watchlist",  group);
        ToggleButton btnAnalytics = navBtn("⋈  Analytics",  group);
        ToggleButton btnWhatIf    = navBtn("?  What-If",    group);

        activeBtn = btnDash;
        btnDash.setSelected(true);

        btnDash.setOnAction(e -> switchView(dashView,      btnDash));
        btnHoldings.setOnAction(e -> switchView(holdingsView, btnHoldings));
        btnWatchlist.setOnAction(e -> switchView(watchlistView, btnWatchlist));
        btnAnalytics.setOnAction(e -> switchView(analyticsView, btnAnalytics));
        btnWhatIf.setOnAction(e -> switchView(whatIfView,   btnWhatIf));

        // Settings button
        Separator sep2 = new Separator();
        Button settingsBtn = new Button("⚙  Settings");
        settingsBtn.getStyleClass().add("nav-settings-btn");
        settingsBtn.setMaxWidth(Double.MAX_VALUE);
        settingsBtn.setOnAction(e -> openSettings());

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        sidebar.getChildren().addAll(
            logo, sep1,
            btnDash, btnHoldings, btnWatchlist, btnAnalytics, btnWhatIf,
            spacer, sep2, settingsBtn
        );
        return sidebar;
    }

    private ToggleButton navBtn(String text, ToggleGroup group) {
        ToggleButton btn = new ToggleButton(text);
        btn.setToggleGroup(group);
        btn.getStyleClass().add("nav-btn");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        return btn;
    }

    private void switchView(javafx.scene.Node target, ToggleButton btn) {
        dashView.setVisible(false);
        holdingsView.setVisible(false);
        watchlistView.setVisible(false);
        analyticsView.setVisible(false);
        whatIfView.setVisible(false);
        target.setVisible(true);
        activeBtn = btn;
        refreshActiveView(target);
    }

    private void refreshActiveView(javafx.scene.Node view) {
        if (view == dashView)      dashView.refresh();
        else if (view == holdingsView)  holdingsView.refresh();
        else if (view == watchlistView) watchlistView.refresh();
        else if (view == analyticsView) analyticsView.refresh();
        // WhatIfView refreshes on user action
    }

    // ─── Header ───────────────────────────────────────────────────────────────

    private HBox buildHeader() {
        headerValue.getStyleClass().add("header-value");
        headerGL.getStyleClass().add("header-gl");
        headerDay.getStyleClass().add("header-day");
        refreshLabel.getStyleClass().add("refresh-label");
        onlineLabel.getStyleClass().add("online-dot");

        VBox valueBox = new VBox(2, new Label("PORTFOLIO VALUE") {{ getStyleClass().add("header-sub-label"); }}, headerValue);
        VBox glBox    = new VBox(2, new Label("TOTAL RETURN")    {{ getStyleClass().add("header-sub-label"); }}, headerGL);
        VBox dayBox   = new VBox(2, new Label("DAY P/L")         {{ getStyleClass().add("header-sub-label"); }}, headerDay);

        Button refreshBtn = new Button("⟳ Refresh");
        refreshBtn.getStyleClass().add("btn-primary");
        refreshBtn.setOnAction(e -> triggerRefresh(refreshBtn));

        Button exportBtn = new Button("↓ CSV");
        exportBtn.getStyleClass().add("btn-secondary");
        exportBtn.setOnAction(e -> exportCSV());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(20);
        header.getStyleClass().add("top-header");
        header.setPadding(new Insets(12, 20, 12, 20));
        header.setAlignment(Pos.CENTER_LEFT);
        header.getChildren().addAll(valueBox, glBox, dayBox, spacer,
            refreshLabel, onlineLabel, refreshBtn, exportBtn);
        return header;
    }

    // ─── Refresh logic ────────────────────────────────────────────────────────

    public void triggerRefresh(Button btn) {
        if (btn != null) { btn.setDisable(true); btn.setText("⟳ Refreshing…"); }
        onlineLabel.setText("◌");
        onlineLabel.setStyle("-fx-text-fill: #6366f1;");

        App.portfolio.refreshAllQuotes(
            () -> Platform.runLater(() -> {
                updateHeader();
                if (btn != null) { btn.setDisable(false); btn.setText("⟳ Refresh"); }
                String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
                refreshLabel.setText("Updated " + time);
                onlineLabel.setText("●");
                onlineLabel.setStyle("-fx-text-fill: #22c55e;");
                refreshActiveView(currentView());
                checkAlerts();
            }),
            msg -> Platform.runLater(() -> {
                if (btn != null) { btn.setDisable(false); btn.setText("⟳ Refresh"); }
                onlineLabel.setText("●");
                onlineLabel.setStyle("-fx-text-fill: #f59e0b;");
                showInfo("Notice", msg);
            })
        );
    }

    private javafx.scene.Node currentView() {
        for (javafx.scene.Node n : contentStack.getChildren()) if (n.isVisible()) return n;
        return dashView;
    }

    private void updateHeader() {
        PortfolioService.Summary s = App.portfolio.summary();
        headerValue.setText(Fmt.currency(s.totalValue()));
        headerGL.setText(Fmt.currency(s.gainLoss()) + " (" + Fmt.pct(s.gainLossPct()) + ")");
        headerGL.setStyle("-fx-text-fill: " + (s.gainLoss() >= 0 ? "#4ade80" : "#f87171") + ";");
        headerDay.setText(Fmt.currency(s.dayChange()));
        headerDay.setStyle("-fx-text-fill: " + (s.dayChange() >= 0 ? "#4ade80" : "#f87171") + ";");
    }

    private void checkAlerts() {
        List<PortfolioService.Alert> alerts = App.portfolio.checkAlerts();
        if (!alerts.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (var a : alerts) {
                sb.append(a.ticker()).append(": price ").append(Fmt.currency(a.price()))
                  .append(" is ").append(a.type().equals("LOW") ? "at or below" : "at or above")
                  .append(" alert threshold ").append(Fmt.currency(a.threshold())).append("\n");
            }
            showInfo("Price Alert", sb.toString().trim());
        }
    }

    // ─── Settings ─────────────────────────────────────────────────────────────

    private void openSettings() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Settings");
        dialog.getDialogPane().getStyleClass().add("dialog-pane");

        String currentKey = App.storage.getSetting("apiKey", "");
        TextField apiKeyField = new TextField(currentKey);
        apiKeyField.setPromptText("Enter your Alpha Vantage API key");
        apiKeyField.getStyleClass().add("dark-field");

        ComboBox<String> intervalCombo = new ComboBox<>();
        intervalCombo.getItems().addAll("Off", "30 sec", "1 min", "5 min", "10 min", "30 min");
        String saved = App.storage.getSetting("refreshInterval", "Off");
        intervalCombo.setValue(saved);
        intervalCombo.getStyleClass().add("dark-combo");

        Button clearCacheBtn = new Button("Clear API Cache");
        clearCacheBtn.getStyleClass().add("btn-secondary");
        clearCacheBtn.setOnAction(e -> {
            try {
                App.storage.clearCache();
                showInfo("Cache", "Cache cleared successfully.");
            } catch (Exception ex) {
                showInfo("Error", ex.getMessage());
            }
        });

        Hyperlink getKeyLink = new Hyperlink("Get a free API key at alphavantage.co →");
        getKeyLink.setStyle("-fx-text-fill: #818cf8;");
        getKeyLink.setOnAction(e -> {
            try { java.awt.Desktop.getDesktop().browse(java.net.URI.create("https://www.alphavantage.co/support/#api-key")); }
            catch (Exception ignored) {}
        });

        GridPane grid = new GridPane();
        grid.setHgap(12); grid.setVgap(12); grid.setPadding(new Insets(16));
        grid.getStyleClass().add("dialog-grid");
        addRow(grid, 0, "Alpha Vantage API Key", apiKeyField);
        addRow(grid, 1, "Auto-Refresh Interval",  intervalCombo);
        grid.add(clearCacheBtn, 1, 2);
        grid.add(getKeyLink,    0, 3, 2, 1);

        Label note = new Label("Free tier: 25 requests/day, 5/minute. Use your own key for full access.");
        note.getStyleClass().add("hint-label");
        note.setWrapText(true);

        VBox content = new VBox(12, grid, note);
        content.setPadding(new Insets(4, 0, 0, 0));

        dialog.getDialogPane().setContent(content);
        ButtonType saveBtn = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);
        dialog.getDialogPane().lookupButton(saveBtn).getStyleClass().add("btn-primary");
        dialog.getDialogPane().setPrefWidth(480);

        // Apply styles
        if (dashView.getScene() != null)
            dialog.getDialogPane().getStylesheets().addAll(dashView.getScene().getStylesheets());

        dialog.setResultConverter(bt -> {
            if (bt == saveBtn) {
                String key = apiKeyField.getText().trim();
                App.storage.setSetting("apiKey", key);
                String interval = intervalCombo.getValue();
                App.storage.setSetting("refreshInterval", interval);
                applyRefreshInterval(interval);
            }
            return null;
        });
        dialog.showAndWait();
    }

    private void applyRefreshInterval(String label) {
        int seconds = switch (label) {
            case "30 sec" -> 30;
            case "1 min"  -> 60;
            case "5 min"  -> 300;
            case "10 min" -> 600;
            case "30 min" -> 1800;
            default       -> 0;
        };
        App.portfolio.scheduleAutoRefresh(seconds,
            () -> Platform.runLater(() -> triggerRefresh(null)));
    }

    // ─── CSV Export ───────────────────────────────────────────────────────────

    private void exportCSV() {
        var rows = App.portfolio.calcAll();
        if (rows.isEmpty()) { showInfo("Export", "No holdings to export."); return; }

        StringBuilder sb = new StringBuilder();
        sb.append("Ticker,Company,Sector,Shares,Purchase Price,Purchase Date,");
        sb.append("Current Price,Cost Basis,Current Value,Gain/Loss $,Gain/Loss %,");
        sb.append("Day Change $,Day Change %,Notes\n");

        for (var r : rows) {
            sb.append(String.join(",",
                r.holding().getTicker(),
                q(r.holding().getName()),
                q(r.holding().getSector()),
                Fmt.shares(r.holding().getShares()),
                String.valueOf(r.holding().getPurchasePrice()),
                r.holding().getPurchaseDate().toString(),
                r.priceAvail() ? String.valueOf(r.currentPrice()) : "",
                String.format("%.2f", r.costBasis()),
                String.format("%.2f", r.currentValue()),
                String.format("%.2f", r.gainLoss()),
                String.format("%.2f", r.gainLossPct()),
                r.priceAvail() ? String.format("%.2f", r.dayChange()) : "",
                r.priceAvail() ? String.format("%.2f", r.dayChangePct()) : "",
                q(r.holding().getNotes())
            )).append("\n");
        }

        var s = App.portfolio.summary();
        sb.append("\nTotal Cost,").append(String.format("%.2f", s.totalCost())).append("\n");
        sb.append("Total Value,").append(String.format("%.2f", s.totalValue())).append("\n");
        sb.append("Total Gain/Loss,").append(String.format("%.2f", s.gainLoss())).append("\n");

        try {
            String filename = "portfolio_" + java.time.LocalDate.now() + ".csv";
            java.nio.file.Path path = java.nio.file.Paths.get(
                System.getProperty("user.home"), "Downloads", filename);
            java.nio.file.Files.writeString(path, sb.toString());
            showInfo("Export", "Saved to:\n" + path);
        } catch (Exception e) {
            showInfo("Export Error", e.getMessage());
        }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private void showInfo(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        if (dashView.getScene() != null)
            alert.getDialogPane().getStylesheets().addAll(dashView.getScene().getStylesheets());
        alert.show();
    }

    private void addRow(GridPane grid, int row, String label, javafx.scene.Node node) {
        Label lbl = new Label(label); lbl.getStyleClass().add("form-label");
        grid.add(lbl, 0, row); grid.add(node, 1, row);
        GridPane.setHgrow(node, Priority.ALWAYS);
        if (node instanceof Region r) r.setMaxWidth(Double.MAX_VALUE);
    }

    private static String q(String s) {
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
