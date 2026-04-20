package com.inventorymanager.gui.controllers;

import com.inventorymanager.gui.AppContext;
import com.inventorymanager.model.Category;
import com.inventorymanager.model.Item;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.List;
import java.util.Optional;

public class InventoryController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private Button btnAdd;
    @FXML private Button btnEdit;
    @FXML private Button btnDelete;
    @FXML private TableView<Item> table;
    @FXML private TableColumn<Item, String> colSku;
    @FXML private TableColumn<Item, String> colName;
    @FXML private TableColumn<Item, String> colCategory;
    @FXML private TableColumn<Item, String> colSupplier;
    @FXML private TableColumn<Item, String> colQty;
    @FXML private TableColumn<Item, String> colPrice;
    @FXML private TableColumn<Item, String> colThreshold;
    @FXML private TableColumn<Item, String> colStatus;
    @FXML private Label statusLabel;

    private AppContext ctx;
    private final ObservableList<Item> items = FXCollections.observableArrayList();
    private FilteredList<Item> filteredItems;

    public void setup(AppContext ctx) {
        this.ctx = ctx;

        setupColumns();
        setupFiltering();
        setupSelection();
        loadCategories();
        refresh();

        if (!ctx.authService.getCurrentUser().isAdmin()) {
            btnAdd.setDisable(true);
            btnDelete.setDisable(true);
        }
    }

    private void setupColumns() {
        table.setColumnResizePolicy(javafx.scene.control.TableView.CONSTRAINED_RESIZE_POLICY);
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

        colPrice.setCellValueFactory(c ->
                new SimpleStringProperty(String.format("$%.2f", c.getValue().getUnitPrice())));
        colPrice.setStyle("-fx-alignment: CENTER_RIGHT;");

        colThreshold.setCellValueFactory(c ->
                new SimpleStringProperty(String.valueOf(c.getValue().getReorderThreshold())));
        colThreshold.setStyle("-fx-alignment: CENTER;");

        colStatus.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().isLowStock() ? "Low Stock" : "OK"));
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Label badge = new Label(value);
                    badge.getStyleClass().add("Low Stock".equals(value) ? "badge-low" : "badge-ok");
                    setGraphic(badge);
                    setText(null);
                }
            }
        });
    }

    private void setupFiltering() {
        filteredItems = new FilteredList<>(items, p -> true);

        searchField.textProperty().addListener((obs, old, val) -> applyFilter());
        categoryFilter.valueProperty().addListener((obs, old, val) -> applyFilter());

        SortedList<Item> sorted = new SortedList<>(filteredItems);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
    }

    private void applyFilter() {
        String search = searchField.getText().trim().toLowerCase();
        String cat = categoryFilter.getValue();

        filteredItems.setPredicate(item -> {
            boolean matchSearch = search.isEmpty()
                    || item.getName().toLowerCase().contains(search)
                    || item.getSku().toLowerCase().contains(search)
                    || (item.getCategoryName() != null && item.getCategoryName().toLowerCase().contains(search))
                    || (item.getSupplierName() != null && item.getSupplierName().toLowerCase().contains(search));

            boolean matchCat = cat == null || "All Categories".equals(cat)
                    || cat.equals(item.getCategoryName());

            return matchSearch && matchCat;
        });

        updateStatus();
    }

    private void setupSelection() {
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            boolean hasSelection = selected != null;
            btnEdit.setDisable(!hasSelection);
            if (ctx.authService.getCurrentUser().isAdmin()) {
                btnDelete.setDisable(!hasSelection);
            }
        });

        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && table.getSelectionModel().getSelectedItem() != null) {
                handleEdit();
            }
        });
    }

    private void loadCategories() {
        List<String> cats = ctx.categoryDAO.findAll().stream()
                .map(Category::getName).toList();
        categoryFilter.setItems(FXCollections.observableArrayList(
                FXCollections.concat(
                        FXCollections.observableArrayList("All Categories"),
                        FXCollections.observableArrayList(cats))));
        categoryFilter.setValue("All Categories");
    }

    private void refresh() {
        items.setAll(ctx.inventoryService.getAllItems());
        updateStatus();
    }

    private void updateStatus() {
        long shown = filteredItems.size();
        long total = items.size();
        long low = items.stream().filter(Item::isLowStock).count();
        statusLabel.setText(shown + " of " + total + " items | " + low + " low stock");
    }

    @FXML
    private void handleAdd() {
        AddEditItemDialog dialog = new AddEditItemDialog(ctx, null);
        dialog.showAndWait().ifPresent(item -> {
            try {
                ctx.inventoryService.addItem(item, ctx.authService.getCurrentUser());
                refresh();
                loadCategories();
            } catch (Exception e) {
                showError("Add failed", e.getMessage());
            }
        });
    }

    @FXML
    private void handleEdit() {
        Item selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        AddEditItemDialog dialog = new AddEditItemDialog(ctx, selected);
        dialog.showAndWait().ifPresent(updated -> {
            try {
                ctx.inventoryService.updateItem(updated, ctx.authService.getCurrentUser());
                refresh();
                loadCategories();
            } catch (Exception e) {
                showError("Update failed", e.getMessage());
            }
        });
    }

    @FXML
    private void handleDelete() {
        Item selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Item");
        confirm.setHeaderText("Delete \"" + selected.getName() + "\"?");
        confirm.setContentText("The item will be soft-deleted and removed from the inventory view. Its transaction history will be preserved.");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            ctx.inventoryService.deleteItem(selected.getId(), ctx.authService.getCurrentUser());
            refresh();
        }
    }

    @FXML
    private void handleImport() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Import Inventory from CSV");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File file = fc.showOpenDialog(table.getScene().getWindow());
        if (file == null) return;

        try {
            var result = ctx.importExportService.importInventory(
                    file, ctx.authService.getCurrentUser(), ctx.categoryDAO);
            refresh();
            loadCategories();

            String msg = result.successCount + " item(s) imported successfully.";
            if (result.hasErrors()) {
                msg += "\n\nErrors:\n" + String.join("\n", result.errors);
                showError("Import completed with errors", msg);
            } else {
                showInfo("Import Successful", msg);
            }
        } catch (Exception e) {
            showError("Import Failed", e.getMessage());
        }
    }

    @FXML
    private void handleExport() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Export Inventory to CSV");
        fc.setInitialFileName("inventory.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File file = fc.showSaveDialog(table.getScene().getWindow());
        if (file == null) return;

        try {
            ctx.importExportService.exportInventory(file);
            showInfo("Export Successful", "Inventory exported to " + file.getName());
        } catch (Exception e) {
            showError("Export Failed", e.getMessage());
        }
    }

    private void showError(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    private void showInfo(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
