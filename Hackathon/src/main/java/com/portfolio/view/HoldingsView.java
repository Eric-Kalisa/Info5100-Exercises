package com.portfolio.view;

import com.portfolio.App;
import com.portfolio.model.Holding;
import com.portfolio.service.PortfolioService;
import com.portfolio.service.PortfolioService.HoldingRow;
import com.portfolio.util.Fmt;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.util.Duration;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class HoldingsView extends BorderPane {

    private final TableView<HoldingRow> table = new TableView<>();

    public HoldingsView() {
        getStyleClass().add("content-root");
        setPadding(new Insets(24));

        // Toolbar
        Button addBtn     = new Button("＋ Add Holding");
        Button refreshBtn = new Button("⟳ Refresh Prices");
        addBtn.getStyleClass().add("btn-primary");
        refreshBtn.getStyleClass().add("btn-secondary");
        addBtn.setOnAction(e -> openHoldingDialog(null));
        refreshBtn.setOnAction(e -> refreshPrices(refreshBtn));

        HBox toolbar = new HBox(12, addBtn, refreshBtn);
        toolbar.setPadding(new Insets(0, 0, 16, 0));
        toolbar.setAlignment(Pos.CENTER_LEFT);

        buildTable();

        VBox card = new VBox(0, table);
        card.getStyleClass().add("card");
        VBox.setVgrow(table, Priority.ALWAYS);

        setTop(toolbar);
        setCenter(card);
    }

    @SuppressWarnings("unchecked")
    private void buildTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.getStyleClass().add("dark-table");
        table.setPlaceholder(new Label("No holdings yet — click '＋ Add Holding' to get started."));

        TableColumn<HoldingRow, String> colTicker = col("TICKER", 90);
        colTicker.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().holding().getTicker()));
        colTicker.setCellFactory(c -> styledCell("ticker-cell"));

        TableColumn<HoldingRow, String> colName = col("COMPANY", 180);
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().holding().getName()));

        TableColumn<HoldingRow, String> colShares = col("SHARES", 80);
        colShares.setCellValueFactory(c -> new SimpleStringProperty(Fmt.shares(c.getValue().holding().getShares())));
        colShares.setStyle("-fx-alignment: CENTER-RIGHT;");

        TableColumn<HoldingRow, String> colBuy = col("BUY @", 100);
        colBuy.setCellValueFactory(c -> new SimpleStringProperty(Fmt.currency(c.getValue().holding().getPurchasePrice())));
        colBuy.setStyle("-fx-alignment: CENTER-RIGHT;");

        TableColumn<HoldingRow, String> colDate = col("DATE", 110);
        colDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().holding().getPurchaseDate().toString()));

        TableColumn<HoldingRow, String> colNow = col("NOW @", 100);
        colNow.setCellValueFactory(c -> new SimpleStringProperty(
            c.getValue().priceAvail() ? Fmt.currency(c.getValue().currentPrice()) : "—"));
        colNow.setStyle("-fx-alignment: CENTER-RIGHT;");

        TableColumn<HoldingRow, String> colValue = col("VALUE", 110);
        colValue.setCellValueFactory(c -> new SimpleStringProperty(Fmt.currency(c.getValue().currentValue())));
        colValue.setStyle("-fx-alignment: CENTER-RIGHT;");

        TableColumn<HoldingRow, String> colGL = col("GAIN/LOSS", 130);
        colGL.setCellValueFactory(c -> {
            HoldingRow r = c.getValue();
            return new SimpleStringProperty(Fmt.currency(r.gainLoss()) + " (" + Fmt.pct(r.gainLossPct()) + ")");
        });
        colGL.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                HoldingRow r = getTableView().getItems().get(getIndex());
                String color = r.gainLoss() >= 0 ? "#4ade80" : "#f87171";
                setStyle("-fx-text-fill: " + color + "; -fx-alignment: CENTER-RIGHT; -fx-font-weight: 600;");
            }
        });

        TableColumn<HoldingRow, String> colDay = col("DAY CHG", 110);
        colDay.setCellValueFactory(c -> {
            HoldingRow r = c.getValue();
            return new SimpleStringProperty(r.priceAvail()
                ? Fmt.currency(r.dayChange()) + " (" + Fmt.pct(r.dayChangePct()) + ")" : "—");
        });
        colDay.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || "—".equals(item)) { setText(item); setStyle(""); return; }
                setText(item);
                HoldingRow r = getTableView().getItems().get(getIndex());
                String color = r.dayChange() >= 0 ? "#4ade80" : "#f87171";
                setStyle("-fx-text-fill: " + color + "; -fx-alignment: CENTER-RIGHT;");
            }
        });

        TableColumn<HoldingRow, String> colSector = col("SECTOR", 150);
        colSector.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().holding().getSector()));

        TableColumn<HoldingRow, Void> colActions = new TableColumn<>("ACTIONS");
        colActions.setPrefWidth(110);
        colActions.setCellFactory(c -> new TableCell<>() {
            final Button edit = new Button("Edit");
            final Button del  = new Button("Delete");
            final HBox box = new HBox(6, edit, del);
            {
                edit.getStyleClass().add("btn-xs");
                del.getStyleClass().addAll("btn-xs", "btn-danger-xs");
                box.setAlignment(Pos.CENTER);
                edit.setOnAction(e -> openHoldingDialog(getTableView().getItems().get(getIndex()).holding()));
                del.setOnAction(e -> {
                    HoldingRow r = getTableView().getItems().get(getIndex());
                    if (confirmDelete(r.holding().getTicker())) {
                        App.portfolio.deleteHolding(r.holding().getId());
                        refresh();
                    }
                });
            }
            @Override protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : box);
            }
        });

        table.getColumns().addAll(
            colTicker, colName, colShares, colBuy, colDate,
            colNow, colValue, colGL, colDay, colSector, colActions
        );
    }

    // ─── Dialog ───────────────────────────────────────────────────────────────

    private void openHoldingDialog(Holding existing) {
        Dialog<Holding> dialog = new Dialog<>();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(getScene().getWindow());
        dialog.setTitle(existing == null ? "Add Holding" : "Edit Holding");
        dialog.getDialogPane().getStylesheets().addAll(getScene().getStylesheets());
        dialog.getDialogPane().getStyleClass().add("dialog-pane");

        // Fields
        TextField tickerField  = styledField(existing != null ? existing.getTicker() : "");
        tickerField.setPromptText("e.g. AAPL");
        TextField nameField    = styledField(existing != null ? existing.getName() : "");
        nameField.setPromptText("Company name");
        TextField sharesField  = styledField(existing != null ? String.valueOf(existing.getShares()) : "");
        sharesField.setPromptText("e.g. 10");
        TextField priceField   = styledField(existing != null ? String.valueOf(existing.getPurchasePrice()) : "");
        priceField.setPromptText("e.g. 150.00");
        DatePicker datePicker  = new DatePicker(existing != null ? existing.getPurchaseDate() : LocalDate.now());
        datePicker.getStyleClass().add("dark-date-picker");
        ComboBox<String> sectorCombo = new ComboBox<>();
        sectorCombo.getItems().addAll(PortfolioService.SECTORS);
        sectorCombo.setValue(existing != null ? existing.getSector() : "Other");
        sectorCombo.getStyleClass().add("dark-combo");
        TextField notesField   = styledField(existing != null ? existing.getNotes() : "");
        notesField.setPromptText("Optional notes");

        // Ticker search autocomplete: fetch on focus-out or Enter
        Label searchStatus = new Label("");
        searchStatus.getStyleClass().add("hint-label");
        PauseTransition searchDelay = new PauseTransition(Duration.millis(600));
        tickerField.textProperty().addListener((obs, o, n) -> {
            searchDelay.setOnFinished(e -> performTickerSearch(n, nameField, sectorCombo, searchStatus));
            searchDelay.playFromStart();
        });

        // Layout
        GridPane grid = new GridPane();
        grid.setHgap(12); grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.getStyleClass().add("dialog-grid");
        addRow(grid, 0, "Ticker *", tickerField);
        addRow(grid, 1, "Company Name", nameField);
        addRow(grid, 2, "Shares *", sharesField);
        addRow(grid, 3, "Purchase Price *", priceField);
        addRow(grid, 4, "Purchase Date *", datePicker);
        addRow(grid, 5, "Sector", sectorCombo);
        addRow(grid, 6, "Notes", notesField);
        grid.add(searchStatus, 1, 7);

        dialog.getDialogPane().setContent(grid);
        ButtonType saveBtn = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);
        dialog.getDialogPane().lookupButton(saveBtn).getStyleClass().add("btn-primary");

        dialog.setResultConverter(bt -> {
            if (bt != saveBtn) return null;
            try {
                Holding h = existing != null ? new Holding() : new Holding();
                if (existing != null) h.setId(existing.getId());
                h.setTicker(tickerField.getText().trim().toUpperCase());
                h.setName(nameField.getText().trim().isEmpty() ? h.getTicker() : nameField.getText().trim());
                h.setShares(Double.parseDouble(sharesField.getText().trim()));
                h.setPurchasePrice(Double.parseDouble(priceField.getText().trim()));
                h.setPurchaseDate(datePicker.getValue());
                h.setSector(sectorCombo.getValue());
                h.setNotes(notesField.getText().trim());
                return h;
            } catch (NumberFormatException ex) {
                showError("Invalid number format for shares or price.");
                return null;
            }
        });

        dialog.showAndWait().ifPresent(h -> {
            if (existing == null) App.portfolio.addHolding(h);
            else App.portfolio.updateHolding(h);
            refresh();
        });
    }

    private void performTickerSearch(String ticker, TextField nameField,
                                     ComboBox<String> sectorCombo, Label status) {
        if (ticker == null || ticker.length() < 1) return;
        status.setText("Searching…");
        CompletableFuture.supplyAsync(() -> App.api.searchSymbol(ticker))
            .thenAccept(results -> Platform.runLater(() -> {
                if (results == null || results.isEmpty()) { status.setText(""); return; }
                Map<String, String> first = results.get(0);
                if (nameField.getText().isBlank()) nameField.setText(first.getOrDefault("name", ""));
                status.setText("Found: " + first.getOrDefault("name", ""));
            }));
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    public void refresh() {
        List<HoldingRow> rows = App.portfolio.calcAll();
        table.getItems().setAll(rows);
    }

    private boolean confirmDelete(String ticker) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Holding");
        alert.setHeaderText("Delete " + ticker + "?");
        alert.setContentText("This cannot be undone.");
        alert.getDialogPane().getStylesheets().addAll(getScene().getStylesheets());
        return alert.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    private void refreshPrices(Button btn) {
        btn.setDisable(true);
        btn.setText("⟳ Refreshing…");
        App.portfolio.refreshAllQuotes(
            () -> Platform.runLater(() -> { refresh(); btn.setDisable(false); btn.setText("⟳ Refresh Prices"); }),
            msg -> Platform.runLater(() -> showError(msg))
        );
    }

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.getDialogPane().getStylesheets().addAll(getScene().getStylesheets());
        a.show();
    }

    private TableColumn<HoldingRow, String> col(String title, int width) {
        TableColumn<HoldingRow, String> col = new TableColumn<>(title);
        col.setPrefWidth(width); col.setResizable(true);
        return col;
    }

    private TableCell<HoldingRow, String> styledCell(String style) {
        return new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                if (!empty) getStyleClass().add(style);
            }
        };
    }

    private TextField styledField(String text) {
        TextField f = new TextField(text);
        f.getStyleClass().add("dark-field");
        return f;
    }

    private void addRow(GridPane grid, int row, String label, javafx.scene.Node field) {
        Label lbl = new Label(label);
        lbl.getStyleClass().add("form-label");
        grid.add(lbl, 0, row);
        grid.add(field, 1, row);
        GridPane.setHgrow(field, Priority.ALWAYS);
        if (field instanceof Region r) r.setMaxWidth(Double.MAX_VALUE);
    }

}
