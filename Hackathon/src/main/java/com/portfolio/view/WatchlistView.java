package com.portfolio.view;

import com.portfolio.App;
import com.portfolio.model.WatchlistItem;
import com.portfolio.model.Quote;
import com.portfolio.util.Fmt;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;

import java.util.List;

public class WatchlistView extends BorderPane {

    private final TableView<WatchlistItem> table = new TableView<>();

    public WatchlistView() {
        getStyleClass().add("content-root");
        setPadding(new Insets(24));

        Button addBtn = new Button("＋ Add to Watchlist");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> openItemDialog(null));

        HBox toolbar = new HBox(12, addBtn);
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
        table.setPlaceholder(new Label("Your watchlist is empty."));

        TableColumn<WatchlistItem, String> colTicker = new TableColumn<>("TICKER");
        colTicker.setPrefWidth(90);
        colTicker.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTicker()));
        colTicker.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty ? null : v);
                if (!empty) getStyleClass().add("ticker-cell");
            }
        });

        TableColumn<WatchlistItem, String> colName = new TableColumn<>("COMPANY");
        colName.setPrefWidth(180);
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));

        TableColumn<WatchlistItem, String> colPrice = new TableColumn<>("CURRENT PRICE");
        colPrice.setPrefWidth(130);
        colPrice.setStyle("-fx-alignment: CENTER-RIGHT;");
        colPrice.setCellValueFactory(c -> {
            Quote q = App.portfolio.getQuote(c.getValue().getTicker());
            return new SimpleStringProperty(q != null ? Fmt.currency(q.getPrice()) : "—");
        });

        TableColumn<WatchlistItem, String> colChange = new TableColumn<>("DAY CHANGE");
        colChange.setPrefWidth(140);
        colChange.setCellValueFactory(c -> {
            Quote q = App.portfolio.getQuote(c.getValue().getTicker());
            if (q == null) return new SimpleStringProperty("—");
            return new SimpleStringProperty(Fmt.currency(q.getChange()) + " (" + Fmt.pct(q.getChangePct()) + ")");
        });
        colChange.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || "—".equals(v)) { setText(v); setStyle(""); return; }
                setText(v);
                WatchlistItem item = getTableView().getItems().get(getIndex());
                Quote q = App.portfolio.getQuote(item.getTicker());
                if (q != null) {
                    String color = q.getChange() >= 0 ? "#4ade80" : "#f87171";
                    setStyle("-fx-text-fill: " + color + "; -fx-alignment: CENTER-RIGHT;");
                }
            }
        });

        TableColumn<WatchlistItem, String> colLow = new TableColumn<>("ALERT LOW");
        colLow.setPrefWidth(100);
        colLow.setStyle("-fx-alignment: CENTER-RIGHT;");
        colLow.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getAlertLow() != null ? Fmt.currency(c.getValue().getAlertLow()) : "—"));

        TableColumn<WatchlistItem, String> colHigh = new TableColumn<>("ALERT HIGH");
        colHigh.setPrefWidth(100);
        colHigh.setStyle("-fx-alignment: CENTER-RIGHT;");
        colHigh.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getAlertHigh() != null ? Fmt.currency(c.getValue().getAlertHigh()) : "—"));

        TableColumn<WatchlistItem, String> colStatus = new TableColumn<>("STATUS");
        colStatus.setPrefWidth(160);
        colStatus.setCellValueFactory(c -> {
            WatchlistItem item = c.getValue();
            Quote q = App.portfolio.getQuote(item.getTicker());
            if (q == null) return new SimpleStringProperty("No data");
            if (item.getAlertLow()  != null && q.getPrice() <= item.getAlertLow())
                return new SimpleStringProperty("⬇ Below " + Fmt.currency(item.getAlertLow()));
            if (item.getAlertHigh() != null && q.getPrice() >= item.getAlertHigh())
                return new SimpleStringProperty("⬆ Above " + Fmt.currency(item.getAlertHigh()));
            return new SimpleStringProperty("✓ Normal");
        });
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                setText(v);
                if (v.startsWith("⬇") || v.startsWith("⬆"))
                    setStyle("-fx-text-fill: #f59e0b; -fx-font-weight: 600;");
                else if (v.startsWith("✓"))
                    setStyle("-fx-text-fill: #4ade80;");
                else
                    setStyle("-fx-text-fill: #94a3b8;");
            }
        });

        TableColumn<WatchlistItem, Void> colActions = new TableColumn<>("ACTIONS");
        colActions.setPrefWidth(100);
        colActions.setCellFactory(col -> new TableCell<>() {
            final Button edit = new Button("Edit");
            final Button del  = new Button("Remove");
            final HBox box = new HBox(6, edit, del);
            {
                edit.getStyleClass().add("btn-xs");
                del.getStyleClass().addAll("btn-xs", "btn-danger-xs");
                box.setAlignment(Pos.CENTER);
                edit.setOnAction(e -> openItemDialog(getTableView().getItems().get(getIndex())));
                del.setOnAction(e -> {
                    WatchlistItem item = getTableView().getItems().get(getIndex());
                    App.portfolio.deleteWatchlistItem(item.getId());
                    refresh();
                });
            }
            @Override protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : box);
            }
        });

        table.getColumns().addAll(
            colTicker, colName, colPrice, colChange, colLow, colHigh, colStatus, colActions
        );
    }

    private void openItemDialog(WatchlistItem existing) {
        Dialog<WatchlistItem> dialog = new Dialog<>();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(getScene().getWindow());
        dialog.setTitle(existing == null ? "Add to Watchlist" : "Edit Watchlist Item");
        dialog.getDialogPane().getStylesheets().addAll(getScene().getStylesheets());
        dialog.getDialogPane().getStyleClass().add("dialog-pane");

        TextField tickerField = field(existing != null ? existing.getTicker() : "");
        tickerField.setPromptText("e.g. AAPL");
        TextField nameField   = field(existing != null ? existing.getName() : "");
        nameField.setPromptText("Optional company name");
        TextField lowField    = field(existing != null && existing.getAlertLow() != null
            ? String.valueOf(existing.getAlertLow()) : "");
        lowField.setPromptText("Alert when price drops below");
        TextField highField   = field(existing != null && existing.getAlertHigh() != null
            ? String.valueOf(existing.getAlertHigh()) : "");
        highField.setPromptText("Alert when price rises above");
        TextField notesField  = field(existing != null ? existing.getNotes() : "");

        GridPane grid = new GridPane();
        grid.setHgap(12); grid.setVgap(10); grid.setPadding(new Insets(16));
        grid.getStyleClass().add("dialog-grid");
        addRow(grid, 0, "Ticker *", tickerField);
        addRow(grid, 1, "Name",     nameField);
        addRow(grid, 2, "Alert Low",  lowField);
        addRow(grid, 3, "Alert High", highField);
        addRow(grid, 4, "Notes",    notesField);

        dialog.getDialogPane().setContent(grid);
        ButtonType saveBtn = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);
        dialog.getDialogPane().lookupButton(saveBtn).getStyleClass().add("btn-primary");

        dialog.setResultConverter(bt -> {
            if (bt != saveBtn) return null;
            WatchlistItem item = existing != null ? existing : new WatchlistItem();
            item.setTicker(tickerField.getText().trim().toUpperCase());
            item.setName(nameField.getText().trim().isEmpty() ? item.getTicker() : nameField.getText().trim());
            item.setAlertLow(lowField.getText().trim().isEmpty()   ? null : Double.parseDouble(lowField.getText().trim()));
            item.setAlertHigh(highField.getText().trim().isEmpty() ? null : Double.parseDouble(highField.getText().trim()));
            item.setNotes(notesField.getText().trim());
            return item;
        });

        dialog.showAndWait().ifPresent(item -> {
            if (existing == null) App.portfolio.addWatchlistItem(item);
            else App.portfolio.updateWatchlistItem(item);
            refresh();
        });
    }

    public void refresh() {
        List<WatchlistItem> items = App.portfolio.getWatchlist();
        table.getItems().setAll(items);
        table.refresh();
    }

    private TextField field(String text) {
        TextField f = new TextField(text);
        f.getStyleClass().add("dark-field");
        return f;
    }

    private void addRow(GridPane grid, int row, String label, javafx.scene.Node node) {
        Label lbl = new Label(label);
        lbl.getStyleClass().add("form-label");
        grid.add(lbl, 0, row);
        grid.add(node, 1, row);
        GridPane.setHgrow(node, Priority.ALWAYS);
        if (node instanceof Region r) r.setMaxWidth(Double.MAX_VALUE);
    }
}
