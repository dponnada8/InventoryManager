package com.inventorymanager.gui.controllers;

import com.inventorymanager.gui.AppContext;
import com.inventorymanager.model.Item;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.List;

public class AlertsController {

    @FXML private Label subtitleLabel;
    @FXML private TextField searchField;
    @FXML private TableView<Item> table;
    @FXML private TableColumn<Item, String> colSku;
    @FXML private TableColumn<Item, String> colName;
    @FXML private TableColumn<Item, String> colCategory;
    @FXML private TableColumn<Item, String> colSupplier;
    @FXML private TableColumn<Item, String> colQty;
    @FXML private TableColumn<Item, String> colThreshold;
    @FXML private TableColumn<Item, String> colShortfall;
    @FXML private TableColumn<Item, String> colAction;
    @FXML private Label statusLabel;

    private AppContext ctx;
    private final ObservableList<Item> items = FXCollections.observableArrayList();
    private FilteredList<Item> filtered;

    public void setup(AppContext ctx) {
        this.ctx = ctx;
        setupColumns();
        setupSearch();
        refresh();
    }

    private void setupColumns() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        colSku.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSku()));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colCategory.setCellValueFactory(c -> {
            String cat = c.getValue().getCategoryName();
            return new SimpleStringProperty(cat != null ? cat : "-");
        });
        colSupplier.setCellValueFactory(c -> {
            String s = c.getValue().getSupplierName();
            return new SimpleStringProperty(s != null ? s : "-");
        });

        colQty.setCellValueFactory(c ->
                new SimpleStringProperty(String.valueOf(c.getValue().getQuantity())));
        colQty.setStyle("-fx-alignment: CENTER_RIGHT;");
        colQty.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) { setText(null); return; }
                setText(val);
                setStyle("-fx-alignment: CENTER_RIGHT; -fx-text-fill: #E74C3C; -fx-font-weight: bold;");
            }
        });

        colThreshold.setCellValueFactory(c ->
                new SimpleStringProperty(String.valueOf(c.getValue().getReorderThreshold())));
        colThreshold.setStyle("-fx-alignment: CENTER_RIGHT;");

        colShortfall.setCellValueFactory(c -> {
            Item item = c.getValue();
            int shortfall = item.getReorderThreshold() - item.getQuantity();
            return new SimpleStringProperty(String.valueOf(Math.max(0, shortfall)));
        });
        colShortfall.setStyle("-fx-alignment: CENTER_RIGHT;");

        colAction.setCellFactory(col -> new TableCell<>() {
            private final TextField qtyInput = new TextField();
            private final Button btn = new Button("Update");
            private final HBox box = new HBox(6, qtyInput, btn);

            {
                qtyInput.setPrefWidth(60);
                qtyInput.setPromptText("New qty");
                btn.getStyleClass().add("btn-primary");
                btn.setPadding(new Insets(3, 10, 3, 10));
                btn.setOnAction(e -> {
                    Item item = getTableView().getItems().get(getIndex());
                    try {
                        int newQty = Integer.parseInt(qtyInput.getText().trim());
                        if (newQty < 0) throw new NumberFormatException();
                        ctx.inventoryService.updateQuantity(
                                item.getId(), newQty, ctx.authService.getCurrentUser());
                        qtyInput.clear();
                        refresh();
                    } catch (NumberFormatException ex) {
                        new Alert(Alert.AlertType.WARNING, "Enter a valid quantity.").showAndWait();
                    }
                });
            }

            @Override protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                setGraphic(empty ? null : box);
            }
        });
    }

    private void setupSearch() {
        filtered = new FilteredList<>(items, p -> true);
        table.setItems(filtered);
        searchField.textProperty().addListener((o, old, v) -> {
            String lower = v.trim().toLowerCase();
            filtered.setPredicate(item -> lower.isEmpty()
                    || item.getName().toLowerCase().contains(lower)
                    || item.getSku().toLowerCase().contains(lower)
                    || (item.getSupplierName() != null && item.getSupplierName().toLowerCase().contains(lower)));
            updateStatus();
        });
    }

    private void refresh() {
        List<Item> lowStock = ctx.inventoryService.getLowStockItems();
        items.setAll(lowStock);

        int count = lowStock.size();
        subtitleLabel.setText(count == 0
                ? "All items are sufficiently stocked."
                : count + " item" + (count == 1 ? " is" : "s are") + " at or below their reorder threshold.");
        updateStatus();
    }

    @FXML
    private void handleExport() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Export Low Stock Report");
        fc.setInitialFileName("low_stock_report.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File file = fc.showSaveDialog(table.getScene().getWindow());
        if (file == null) return;

        try (var writer = new com.opencsv.CSVWriter(new java.io.FileWriter(file))) {
            writer.writeNext(new String[]{"sku", "name", "category", "supplier", "quantity", "threshold", "shortfall"});
            for (Item item : filtered) {
                writer.writeNext(new String[]{
                        item.getSku(), item.getName(),
                        item.getCategoryName() != null ? item.getCategoryName() : "",
                        item.getSupplierName() != null ? item.getSupplierName() : "",
                        String.valueOf(item.getQuantity()),
                        String.valueOf(item.getReorderThreshold()),
                        String.valueOf(Math.max(0, item.getReorderThreshold() - item.getQuantity()))
                });
            }
            new Alert(Alert.AlertType.INFORMATION, filtered.size() + " items exported.").showAndWait();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Export failed: " + e.getMessage()).showAndWait();
        }
    }

    private void updateStatus() {
        statusLabel.setText(filtered.size() + " item" + (filtered.size() == 1 ? "" : "s") + " below threshold");
    }
}
