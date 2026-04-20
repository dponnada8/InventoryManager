package com.inventorymanager.gui.controllers;

import com.inventorymanager.gui.AppContext;
import com.inventorymanager.model.Transaction;
import com.inventorymanager.model.User;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class HistoryController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> actionFilter;
    @FXML private ComboBox<String> userFilter;
    @FXML private DatePicker fromDate;
    @FXML private DatePicker toDate;
    @FXML private TableView<Transaction> table;
    @FXML private TableColumn<Transaction, String> colTime;
    @FXML private TableColumn<Transaction, String> colItem;
    @FXML private TableColumn<Transaction, String> colAction;
    @FXML private TableColumn<Transaction, String> colUser;
    @FXML private TableColumn<Transaction, String> colBefore;
    @FXML private TableColumn<Transaction, String> colAfter;
    @FXML private TableColumn<Transaction, String> colDelta;
    @FXML private TableColumn<Transaction, String> colNote;
    @FXML private Label statusLabel;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("MMM d yyyy, HH:mm");

    private AppContext ctx;
    private final ObservableList<Transaction> all = FXCollections.observableArrayList();
    private FilteredList<Transaction> filtered;

    public void setup(AppContext ctx) {
        this.ctx = ctx;
        setupColumns();
        setupFilters();
        refresh();
    }

    private void setupColumns() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        colTime.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getTimestamp() != null
                        ? c.getValue().getTimestamp().format(FMT) : ""));

        colItem.setCellValueFactory(c -> {
            Transaction tx = c.getValue();
            String name = tx.getItemName() != null ? tx.getItemName() : "";
            String sku  = tx.getItemSku()  != null ? "(" + tx.getItemSku() + ")" : "";
            return new SimpleStringProperty(name + " " + sku);
        });

        colAction.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getAction().name().replace("_", " ")));
        colAction.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) { setText(null); setGraphic(null); return; }
                Label badge = new Label(val);
                badge.getStyleClass().add(switch (val) {
                    case "ADD"             -> "badge-ok";
                    case "DELETE"          -> "badge-low";
                    case "QUANTITY CHANGE" -> "badge-admin";
                    default                -> "badge-admin";
                });
                setGraphic(badge); setText(null);
            }
        });

        colUser.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getUsername() != null ? c.getValue().getUsername() : ""));

        colBefore.setCellValueFactory(c -> new SimpleStringProperty(
                String.valueOf(c.getValue().getQuantityBefore())));
        colBefore.setStyle("-fx-alignment: CENTER_RIGHT;");

        colAfter.setCellValueFactory(c -> new SimpleStringProperty(
                String.valueOf(c.getValue().getQuantityAfter())));
        colAfter.setStyle("-fx-alignment: CENTER_RIGHT;");

        colDelta.setCellValueFactory(c -> {
            int delta = c.getValue().getQuantityDelta();
            return new SimpleStringProperty(delta > 0 ? "+" + delta : String.valueOf(delta));
        });
        colDelta.setStyle("-fx-alignment: CENTER_RIGHT;");
        colDelta.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) { setText(null); return; }
                setText(val);
                setStyle("-fx-alignment: CENTER_RIGHT; -fx-text-fill: "
                        + (val.startsWith("+") ? "#27AE60" : val.startsWith("-") ? "#E74C3C" : "#555555") + ";");
            }
        });

        colNote.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getNote() != null ? c.getValue().getNote() : ""));
    }

    private void setupFilters() {
        List<String> actions = List.of("All Actions", "ADD", "UPDATE", "DELETE", "QUANTITY CHANGE");
        actionFilter.setItems(FXCollections.observableArrayList(actions));
        actionFilter.setValue("All Actions");

        filtered = new FilteredList<>(all, p -> true);
        table.setItems(filtered);

        searchField.textProperty().addListener((o, old, v) -> applyFilter());
        actionFilter.valueProperty().addListener((o, old, v) -> applyFilter());
        userFilter.valueProperty().addListener((o, old, v) -> applyFilter());
        fromDate.valueProperty().addListener((o, old, v) -> applyFilter());
        toDate.valueProperty().addListener((o, old, v) -> applyFilter());
    }

    private void refresh() {
        all.setAll(ctx.reportService.getFullHistory());

        List<String> users = all.stream()
                .map(Transaction::getUsername)
                .filter(u -> u != null && !u.isEmpty())
                .distinct().sorted().toList();
        List<String> userOptions = new java.util.ArrayList<>();
        userOptions.add("All Users");
        userOptions.addAll(users);
        userFilter.setItems(FXCollections.observableArrayList(userOptions));
        userFilter.setValue("All Users");

        updateStatus();
    }

    private void applyFilter() {
        String search = searchField.getText().trim().toLowerCase();
        String action = actionFilter.getValue();
        String user   = userFilter.getValue();
        LocalDate from = fromDate.getValue();
        LocalDate to   = toDate.getValue();

        filtered.setPredicate(tx -> {
            if (!search.isEmpty()) {
                String itemName = tx.getItemName() != null ? tx.getItemName().toLowerCase() : "";
                String itemSku  = tx.getItemSku()  != null ? tx.getItemSku().toLowerCase()  : "";
                if (!itemName.contains(search) && !itemSku.contains(search)) return false;
            }
            if (action != null && !action.equals("All Actions")) {
                if (!tx.getAction().name().replace("_", " ").equals(action)) return false;
            }
            if (user != null && !user.equals("All Users")) {
                if (!user.equals(tx.getUsername())) return false;
            }
            if (from != null && tx.getTimestamp() != null) {
                if (tx.getTimestamp().toLocalDate().isBefore(from)) return false;
            }
            if (to != null && tx.getTimestamp() != null) {
                if (tx.getTimestamp().toLocalDate().isAfter(to)) return false;
            }
            return true;
        });

        updateStatus();
    }

    @FXML
    private void handleClear() {
        searchField.clear();
        actionFilter.setValue("All Actions");
        userFilter.setValue("All Users");
        fromDate.setValue(null);
        toDate.setValue(null);
    }

    @FXML
    private void handleExport() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Export Transaction History");
        fc.setInitialFileName("transactions.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File file = fc.showSaveDialog(table.getScene().getWindow());
        if (file == null) return;

        try {
            ctx.importExportService.exportTransactions(file, List.copyOf(filtered));
            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setHeaderText(null);
            a.setContentText(filtered.size() + " transactions exported to " + file.getName());
            a.showAndWait();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Export failed: " + e.getMessage()).showAndWait();
        }
    }

    private void updateStatus() {
        statusLabel.setText(filtered.size() + " of " + all.size() + " transactions");
    }
}
