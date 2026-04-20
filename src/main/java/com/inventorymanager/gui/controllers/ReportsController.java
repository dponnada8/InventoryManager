package com.inventorymanager.gui.controllers;

import com.inventorymanager.gui.AppContext;
import com.inventorymanager.model.Item;
import com.inventorymanager.model.Transaction;
import com.inventorymanager.service.ReportService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ReportsController {

    @FXML private Button btnInventory;
    @FXML private Button btnLowStock;
    @FXML private Button btnTopItems;
    @FXML private Button btnMovement;
    @FXML private Label reportTitleLabel;
    @FXML private javafx.scene.layout.HBox dateRangeBox;
    @FXML private DatePicker fromDate;
    @FXML private DatePicker toDate;
    @FXML private TableView<Object> table;
    @FXML private Label statusLabel;

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("MMM d yyyy, HH:mm");

    private AppContext ctx;
    private ReportType currentReport = null;

    private enum ReportType { INVENTORY, LOW_STOCK, TOP_ITEMS, MOVEMENT }

    public void setup(AppContext ctx) {
        this.ctx = ctx;
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        btnInventory.setOnAction(e -> loadReport(ReportType.INVENTORY));
        btnLowStock .setOnAction(e -> loadReport(ReportType.LOW_STOCK));
        btnTopItems .setOnAction(e -> loadReport(ReportType.TOP_ITEMS));
        btnMovement .setOnAction(e -> loadReport(ReportType.MOVEMENT));

        updateCardStyles(null);
        statusLabel.setText("Select a report to begin.");
    }

    private void loadReport(ReportType type) {
        currentReport = type;
        updateCardStyles(type);
        boolean showDates = type == ReportType.MOVEMENT;
        dateRangeBox.setVisible(showDates);
        dateRangeBox.setManaged(showDates);

        switch (type) {
            case INVENTORY  -> loadInventorySummary();
            case LOW_STOCK  -> loadLowStock();
            case TOP_ITEMS  -> loadTopItems();
            case MOVEMENT   -> loadMovement();
        }
    }

    @SuppressWarnings("unchecked")
    private void loadInventorySummary() {
        reportTitleLabel.setText("Inventory Summary");
        ReportService.InventorySummary summary = ctx.reportService.getInventorySummary();
        List<Item> items = ctx.inventoryService.getAllItems();

        table.getColumns().clear();
        TableColumn<Object, String> colSku      = col("SKU",      0.12f, o -> ((Item)o).getSku());
        TableColumn<Object, String> colName     = col("Name",     0.25f, o -> ((Item)o).getName());
        TableColumn<Object, String> colCategory = col("Category", 0.16f, o -> nvl(((Item)o).getCategoryName()));
        TableColumn<Object, String> colSupplier = col("Supplier", 0.16f, o -> nvl(((Item)o).getSupplierName()));
        TableColumn<Object, String> colQty      = col("Qty",      0.09f, o -> String.valueOf(((Item)o).getQuantity()));
        TableColumn<Object, String> colPrice    = col("Unit Price",0.11f, o -> String.format("$%.2f", ((Item)o).getUnitPrice()));
        TableColumn<Object, String> colValue    = col("Total Value",0.11f, o -> String.format("$%,.2f", ((Item)o).getTotalValue()));
        colQty.setStyle("-fx-alignment: CENTER_RIGHT;");
        colPrice.setStyle("-fx-alignment: CENTER_RIGHT;");
        colValue.setStyle("-fx-alignment: CENTER_RIGHT;");

        table.getColumns().addAll(colSku, colName, colCategory, colSupplier, colQty, colPrice, colValue);
        ObservableList<Object> data = FXCollections.observableArrayList(items);
        table.setItems(data);

        statusLabel.setText(String.format(
                "%d items | Total value: $%,.2f | Low stock: %d | Categories: %d",
                summary.totalItems, summary.totalValue,
                summary.lowStockCount, summary.itemCountByCategory.size()));
    }

    @SuppressWarnings("unchecked")
    private void loadLowStock() {
        reportTitleLabel.setText("Low Stock Report");
        List<Item> items = ctx.inventoryService.getLowStockItems();

        table.getColumns().clear();
        TableColumn<Object, String> colSku       = col("SKU",       0.12f, o -> ((Item)o).getSku());
        TableColumn<Object, String> colName      = col("Name",      0.25f, o -> ((Item)o).getName());
        TableColumn<Object, String> colSupplier  = col("Supplier",  0.18f, o -> nvl(((Item)o).getSupplierName()));
        TableColumn<Object, String> colQty       = col("In Stock",  0.12f, o -> String.valueOf(((Item)o).getQuantity()));
        TableColumn<Object, String> colThreshold = col("Threshold", 0.12f, o -> String.valueOf(((Item)o).getReorderThreshold()));
        TableColumn<Object, String> colShortfall = col("Shortfall", 0.12f, o -> {
            int s = ((Item)o).getReorderThreshold() - ((Item)o).getQuantity();
            return String.valueOf(Math.max(0, s));
        });
        colQty.setStyle("-fx-alignment: CENTER_RIGHT;");
        colThreshold.setStyle("-fx-alignment: CENTER_RIGHT;");
        colShortfall.setStyle("-fx-alignment: CENTER_RIGHT;");

        table.getColumns().addAll(colSku, colName, colSupplier, colQty, colThreshold, colShortfall);
        table.setItems(FXCollections.observableArrayList(items));
        statusLabel.setText(items.size() + " item" + (items.size() == 1 ? "" : "s") + " at or below reorder threshold");
    }

    @SuppressWarnings("unchecked")
    private void loadTopItems() {
        reportTitleLabel.setText("Top Items by Value");
        List<Item> items = ctx.reportService.getTopItemsByValue(50);

        table.getColumns().clear();
        TableColumn<Object, String> colRank     = col("Rank",        0.07f, o -> String.valueOf(items.indexOf(o) + 1));
        TableColumn<Object, String> colSku      = col("SKU",         0.12f, o -> ((Item)o).getSku());
        TableColumn<Object, String> colName     = col("Name",        0.24f, o -> ((Item)o).getName());
        TableColumn<Object, String> colCategory = col("Category",    0.16f, o -> nvl(((Item)o).getCategoryName()));
        TableColumn<Object, String> colQty      = col("Qty",         0.09f, o -> String.valueOf(((Item)o).getQuantity()));
        TableColumn<Object, String> colPrice    = col("Unit Price",  0.13f, o -> String.format("$%.2f", ((Item)o).getUnitPrice()));
        TableColumn<Object, String> colValue    = col("Total Value", 0.14f, o -> String.format("$%,.2f", ((Item)o).getTotalValue()));
        colRank.setStyle("-fx-alignment: CENTER;");
        colQty.setStyle("-fx-alignment: CENTER_RIGHT;");
        colPrice.setStyle("-fx-alignment: CENTER_RIGHT;");
        colValue.setStyle("-fx-alignment: CENTER_RIGHT;");

        table.getColumns().addAll(colRank, colSku, colName, colCategory, colQty, colPrice, colValue);
        table.setItems(FXCollections.observableArrayList(items));
        statusLabel.setText("Top " + items.size() + " items by total inventory value");
    }

    @SuppressWarnings("unchecked")
    private void loadMovement() {
        reportTitleLabel.setText("Stock Movement");
        LocalDate from = fromDate.getValue();
        LocalDate to   = toDate.getValue();
        LocalDateTime dtFrom = from != null ? from.atStartOfDay() : null;
        LocalDateTime dtTo   = to   != null ? to.atTime(23, 59, 59) : null;

        List<Transaction> txs = (dtFrom != null && dtTo != null)
                ? ctx.reportService.getStockMovement(dtFrom, dtTo)
                : ctx.reportService.getFullHistory();

        table.getColumns().clear();
        TableColumn<Object, String> colTime   = col("Timestamp",  0.16f, o -> {
            var ts = ((Transaction)o).getTimestamp();
            return ts != null ? ts.format(TS_FMT) : "";
        });
        TableColumn<Object, String> colItem   = col("Item",       0.22f, o -> {
            Transaction tx = (Transaction)o;
            String n = nvl(tx.getItemName()), s = tx.getItemSku() != null ? " (" + tx.getItemSku() + ")" : "";
            return n + s;
        });
        TableColumn<Object, String> colAction = col("Action",     0.13f, o ->
                ((Transaction)o).getAction().name().replace("_", " "));
        TableColumn<Object, String> colUser   = col("User",       0.11f, o -> nvl(((Transaction)o).getUsername()));
        TableColumn<Object, String> colBefore = col("Before",     0.09f, o -> String.valueOf(((Transaction)o).getQuantityBefore()));
        TableColumn<Object, String> colAfter  = col("After",      0.09f, o -> String.valueOf(((Transaction)o).getQuantityAfter()));
        TableColumn<Object, String> colDelta  = col("Change",     0.11f, o -> {
            int d = ((Transaction)o).getQuantityDelta();
            return (d >= 0 ? "+" : "") + d;
        });
        TableColumn<Object, String> colNote   = col("Note",       0.09f, o -> nvl(((Transaction)o).getNote()));
        colBefore.setStyle("-fx-alignment: CENTER_RIGHT;");
        colAfter .setStyle("-fx-alignment: CENTER_RIGHT;");
        colDelta .setStyle("-fx-alignment: CENTER_RIGHT;");

        table.getColumns().addAll(colTime, colItem, colAction, colUser, colBefore, colAfter, colDelta, colNote);
        table.setItems(FXCollections.observableArrayList(txs));
        statusLabel.setText(txs.size() + " transaction" + (txs.size() == 1 ? "" : "s")
                + (dtFrom != null ? " | " + from + " → " + to : ""));
    }

    @FXML
    private void handleExportCsv() {
        if (currentReport == null) { warn("Select a report first."); return; }

        FileChooser fc = new FileChooser();
        fc.setTitle("Export CSV");
        fc.setInitialFileName(csvName());
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File file = fc.showSaveDialog(table.getScene().getWindow());
        if (file == null) return;

        try {
            switch (currentReport) {
                case INVENTORY -> exportInventoryCsv(file);
                case LOW_STOCK -> exportLowStockCsv(file);
                case TOP_ITEMS -> exportTopItemsCsv(file);
                case MOVEMENT  -> exportMovementCsv(file);
            }
            info("Exported " + table.getItems().size() + " rows to " + file.getName());
        } catch (Exception e) {
            error("CSV export failed: " + e.getMessage());
        }
    }

    private void exportInventoryCsv(File file) throws Exception {
        try (var w = new com.opencsv.CSVWriter(new java.io.FileWriter(file))) {
            w.writeNext(new String[]{"sku","name","category","supplier","quantity","unit_price","total_value"});
            for (Object o : table.getItems()) {
                Item i = (Item) o;
                w.writeNext(new String[]{
                        i.getSku(), i.getName(), nvl(i.getCategoryName()), nvl(i.getSupplierName()),
                        String.valueOf(i.getQuantity()),
                        String.format("%.2f", i.getUnitPrice()),
                        String.format("%.2f", i.getTotalValue())
                });
            }
        }
    }

    private void exportLowStockCsv(File file) throws Exception {
        try (var w = new com.opencsv.CSVWriter(new java.io.FileWriter(file))) {
            w.writeNext(new String[]{"sku","name","supplier","quantity","threshold","shortfall"});
            for (Object o : table.getItems()) {
                Item i = (Item) o;
                int s = Math.max(0, i.getReorderThreshold() - i.getQuantity());
                w.writeNext(new String[]{
                        i.getSku(), i.getName(), nvl(i.getSupplierName()),
                        String.valueOf(i.getQuantity()), String.valueOf(i.getReorderThreshold()), String.valueOf(s)
                });
            }
        }
    }

    private void exportTopItemsCsv(File file) throws Exception {
        try (var w = new com.opencsv.CSVWriter(new java.io.FileWriter(file))) {
            w.writeNext(new String[]{"rank","sku","name","category","quantity","unit_price","total_value"});
            int rank = 1;
            for (Object o : table.getItems()) {
                Item i = (Item) o;
                w.writeNext(new String[]{
                        String.valueOf(rank++), i.getSku(), i.getName(), nvl(i.getCategoryName()),
                        String.valueOf(i.getQuantity()),
                        String.format("%.2f", i.getUnitPrice()),
                        String.format("%.2f", i.getTotalValue())
                });
            }
        }
    }

    private void exportMovementCsv(File file) throws Exception {
        try (var w = new com.opencsv.CSVWriter(new java.io.FileWriter(file))) {
            w.writeNext(new String[]{"timestamp","item","sku","action","user","qty_before","qty_after","change","note"});
            for (Object o : table.getItems()) {
                Transaction tx = (Transaction) o;
                w.writeNext(new String[]{
                        tx.getTimestamp() != null ? tx.getTimestamp().format(TS_FMT) : "",
                        nvl(tx.getItemName()), nvl(tx.getItemSku()),
                        tx.getAction().name(), nvl(tx.getUsername()),
                        String.valueOf(tx.getQuantityBefore()), String.valueOf(tx.getQuantityAfter()),
                        String.valueOf(tx.getQuantityDelta()), nvl(tx.getNote())
                });
            }
        }
    }

    @FXML
    private void handleExportPdf() {
        if (currentReport == null) { warn("Select a report first."); return; }

        FileChooser fc = new FileChooser();
        fc.setTitle("Export PDF");
        fc.setInitialFileName(pdfName());
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        File file = fc.showSaveDialog(table.getScene().getWindow());
        if (file == null) return;

        try {
            var pdf = new com.inventorymanager.service.PdfExportService();
            switch (currentReport) {
                case INVENTORY -> {
                    var summary = ctx.reportService.getInventorySummary();
                    pdf.exportInventorySummary(file, summary, ctx.inventoryService.getAllItems());
                }
                case LOW_STOCK -> pdf.exportLowStockReport(file, ctx.inventoryService.getLowStockItems());
                case TOP_ITEMS -> pdf.exportTopItemsByValue(file, ctx.reportService.getTopItemsByValue(50));
                case MOVEMENT  -> {
                    LocalDate from = fromDate.getValue();
                    LocalDate to   = toDate.getValue();
                    LocalDateTime dtFrom = from != null ? from.atStartOfDay() : null;
                    LocalDateTime dtTo   = to   != null ? to.atTime(23, 59, 59) : null;
                    List<Transaction> txs = (dtFrom != null && dtTo != null)
                            ? ctx.reportService.getStockMovement(dtFrom, dtTo)
                            : ctx.reportService.getFullHistory();
                    pdf.exportStockMovement(file, txs, dtFrom, dtTo);
                }
            }
            info("PDF saved to " + file.getName());
        } catch (Exception e) {
            error("PDF export failed: " + e.getMessage());
        }
    }

    private <T> TableColumn<Object, String> col(String header, float widthFraction,
                                                 java.util.function.Function<Object, String> extractor) {
        TableColumn<Object, String> c = new TableColumn<>(header);
        c.setCellValueFactory(cd -> new SimpleStringProperty(extractor.apply(cd.getValue())));
        c.setPrefWidth(widthFraction * 980);
        return c;
    }

    private void updateCardStyles(ReportType active) {
        for (Button b : List.of(btnInventory, btnLowStock, btnTopItems, btnMovement)) {
            b.getStyleClass().removeAll("report-card-active");
        }
        if (active == null) return;
        Button activeBtn = switch (active) {
            case INVENTORY -> btnInventory;
            case LOW_STOCK -> btnLowStock;
            case TOP_ITEMS -> btnTopItems;
            case MOVEMENT  -> btnMovement;
        };
        activeBtn.getStyleClass().add("report-card-active");
    }

    private String csvName() {
        return switch (currentReport) {
            case INVENTORY -> "inventory_summary.csv";
            case LOW_STOCK -> "low_stock_report.csv";
            case TOP_ITEMS -> "top_items_by_value.csv";
            case MOVEMENT  -> "stock_movement.csv";
        };
    }

    private String pdfName() {
        return switch (currentReport) {
            case INVENTORY -> "inventory_summary.pdf";
            case LOW_STOCK -> "low_stock_report.pdf";
            case TOP_ITEMS -> "top_items_by_value.pdf";
            case MOVEMENT  -> "stock_movement.pdf";
        };
    }

    private static String nvl(String s) { return s != null ? s : ""; }

    private void info(String msg) {
        new Alert(Alert.AlertType.INFORMATION, msg).showAndWait();
    }
    private void warn(String msg) {
        new Alert(Alert.AlertType.WARNING, msg).showAndWait();
    }
    private void error(String msg) {
        new Alert(Alert.AlertType.ERROR, msg).showAndWait();
    }
}
