package com.inventorymanager.gui.controllers;

import com.inventorymanager.gui.AppContext;
import com.inventorymanager.model.Transaction;
import com.inventorymanager.service.ReportService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class DashboardController {

    @FXML private VBox cardTotalItems;
    @FXML private VBox cardTotalValue;
    @FXML private VBox cardLowStock;
    @FXML private VBox cardCategories;

    @FXML private BarChart<String, Number> categoryChart;
    @FXML private PieChart valueChart;

    @FXML private TableView<Transaction> recentTable;
    @FXML private TableColumn<Transaction, String> colTxTime;
    @FXML private TableColumn<Transaction, String> colTxItem;
    @FXML private TableColumn<Transaction, String> colTxAction;
    @FXML private TableColumn<Transaction, String> colTxUser;
    @FXML private TableColumn<Transaction, Integer> colTxQtyAfter;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("MMM d, HH:mm");

    public void setup(AppContext ctx) {
        ReportService.InventorySummary summary = ctx.reportService.getInventorySummary();

        buildCard(cardTotalItems, "TOTAL ITEMS", String.valueOf(summary.totalItems), "active items", "card-value");
        buildCard(cardTotalValue, "INVENTORY VALUE",
                String.format("$%,.2f", summary.totalValue), "at current prices", "card-value");
        buildCard(cardLowStock, "LOW STOCK", String.valueOf(summary.lowStockCount),
                "items need attention", summary.lowStockCount > 0 ? "card-value-alert" : "card-value");
        buildCard(cardCategories, "CATEGORIES",
                String.valueOf(summary.itemCountByCategory.size()), "product categories", "card-value");

        buildCategoryChart(summary.itemCountByCategory);
        buildValueChart(summary.valueByCategoryCategory);
        buildRecentTable(ctx);
    }

    private void buildCard(VBox card, String title, String value, String sub, String valueStyle) {
        Label lbl = new Label(title);
        lbl.getStyleClass().add("card-label");

        Label val = new Label(value);
        val.getStyleClass().add(valueStyle);

        Label subLbl = new Label(sub);
        subLbl.getStyleClass().add("card-sub");

        card.getChildren().setAll(lbl, val, subLbl);
    }

    private void buildCategoryChart(Map<String, Long> byCategory) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        byCategory.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .forEach(e -> series.getData().add(
                        new XYChart.Data<>(e.getKey(), e.getValue())));
        categoryChart.getData().setAll(series);
        categoryChart.getYAxis().setLabel("Items");
        categoryChart.setStyle("-fx-background-color: transparent;");
    }

    private void buildValueChart(Map<String, Double> byValue) {
        List<PieChart.Data> data = byValue.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .map(e -> new PieChart.Data(
                        e.getKey() + String.format(" ($%,.0f)", e.getValue()), e.getValue()))
                .toList();
        valueChart.setData(FXCollections.observableArrayList(data));
        valueChart.setStyle("-fx-background-color: transparent;");
    }

    private void buildRecentTable(AppContext ctx) {
        recentTable.setColumnResizePolicy(javafx.scene.control.TableView.CONSTRAINED_RESIZE_POLICY);
        colTxTime.setCellValueFactory(c -> {
            Transaction tx = c.getValue();
            String ts = tx.getTimestamp() != null ? tx.getTimestamp().format(FMT) : "";
            return new javafx.beans.property.SimpleStringProperty(ts);
        });
        colTxItem.setCellValueFactory(c ->
                new javafx.beans.property.SimpleStringProperty(
                        c.getValue().getItemName() + " (" + c.getValue().getItemSku() + ")"));
        colTxAction.setCellValueFactory(c ->
                new javafx.beans.property.SimpleStringProperty(
                        c.getValue().getAction().name().replace("_", " ")));
        colTxUser.setCellValueFactory(c ->
                new javafx.beans.property.SimpleStringProperty(c.getValue().getUsername()));
        colTxQtyAfter.setCellValueFactory(new PropertyValueFactory<>("quantityAfter"));

        List<Transaction> recent = ctx.reportService.getFullHistory().stream().limit(15).toList();
        recentTable.setItems(FXCollections.observableArrayList(recent));
        recentTable.setPlaceholder(new Label("No transactions yet."));
    }
}
