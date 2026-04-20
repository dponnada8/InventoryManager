package com.inventorymanager.service;

import com.inventorymanager.model.Item;
import com.inventorymanager.model.Transaction;
import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import com.opencsv.exceptions.CsvValidationException;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class ImportExportService {

    private static final String[] ITEM_HEADERS = {
            "id", "sku", "name", "category", "supplier", "quantity", "unit_price", "reorder_threshold"
    };
    private static final String[] TRANSACTION_HEADERS = {
            "id", "timestamp", "item_sku", "item_name", "username",
            "action", "quantity_before", "quantity_after", "quantity_delta", "note"
    };

    private final InventoryService inventoryService;

    public ImportExportService(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    public void exportInventory(File file) throws IOException {
        List<Item> items = inventoryService.getAllItems();
        try (CSVWriter writer = new CSVWriter(new FileWriter(file))) {
            writer.writeNext(ITEM_HEADERS);
            for (Item item : items) {
                writer.writeNext(new String[]{
                        String.valueOf(item.getId()),
                        item.getSku(),
                        item.getName(),
                        item.getCategoryName() != null ? item.getCategoryName() : "",
                        item.getSupplierName() != null ? item.getSupplierName() : "",
                        String.valueOf(item.getQuantity()),
                        String.valueOf(item.getUnitPrice()),
                        String.valueOf(item.getReorderThreshold())
                });
            }
        }
    }

    public void exportTransactions(File file, List<Transaction> transactions) throws IOException {
        try (CSVWriter writer = new CSVWriter(new FileWriter(file))) {
            writer.writeNext(TRANSACTION_HEADERS);
            for (Transaction tx : transactions) {
                writer.writeNext(new String[]{
                        String.valueOf(tx.getId()),
                        tx.getTimestamp() != null ? tx.getTimestamp().toString() : "",
                        tx.getItemSku() != null ? tx.getItemSku() : "",
                        tx.getItemName() != null ? tx.getItemName() : "",
                        tx.getUsername() != null ? tx.getUsername() : "",
                        tx.getAction().name(),
                        String.valueOf(tx.getQuantityBefore()),
                        String.valueOf(tx.getQuantityAfter()),
                        String.valueOf(tx.getQuantityDelta()),
                        tx.getNote() != null ? tx.getNote() : ""
                });
            }
        }
    }

    public ImportResult importInventory(File file, com.inventorymanager.model.User actor,
                                        com.inventorymanager.db.CategoryDAO categoryDAO) throws IOException {
        List<String> errors = new ArrayList<>();
        int successCount = 0;
        int rowNum = 1;

        try (CSVReader reader = new CSVReader(new FileReader(file))) {
            String[] headers = reader.readNext(); // skip header
            if (headers == null) {
                errors.add("File is empty");
                return new ImportResult(0, errors);
            }

            String[] row;
            while ((row = reader.readNext()) != null) {
                rowNum++;
                try {
                    Item item = parseRow(row, rowNum, categoryDAO);
                    inventoryService.addItem(item, actor);
                    successCount++;
                } catch (Exception e) {
                    errors.add("Row " + rowNum + ": " + e.getMessage());
                }
            }
        } catch (CsvValidationException e) {
            errors.add("CSV parse error: " + e.getMessage());
        }

        return new ImportResult(successCount, errors);
    }

    private Item parseRow(String[] row, int rowNum, com.inventorymanager.db.CategoryDAO categoryDAO) {
        if (row.length < 6) {
            throw new IllegalArgumentException("expected at least 6 columns (sku, name, category, supplier, quantity, unit_price)");
        }

        String sku = row[0].trim();
        String name = row[1].trim();
        String categoryName = row[2].trim();
        String supplierName = row[3].trim();
        String qtyStr = row[4].trim();
        String priceStr = row[5].trim();
        String thresholdStr = row.length > 6 ? row[6].trim() : "0";

        if (sku.isEmpty()) throw new IllegalArgumentException("SKU is required");
        if (name.isEmpty()) throw new IllegalArgumentException("Name is required");

        int quantity;
        double unitPrice;
        int threshold;
        try {
            quantity = Integer.parseInt(qtyStr);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid quantity: " + qtyStr);
        }
        try {
            unitPrice = Double.parseDouble(priceStr);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid unit_price: " + priceStr);
        }
        try {
            threshold = thresholdStr.isEmpty() ? 0 : Integer.parseInt(thresholdStr);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid reorder_threshold: " + thresholdStr);
        }

        int categoryId = 0;
        if (!categoryName.isEmpty()) {
            categoryId = categoryDAO.findByName(categoryName)
                    .map(c -> c.getId())
                    .orElse(0);
        }

        return new Item(sku, name, categoryId, supplierName.isEmpty() ? null : supplierName,
                quantity, unitPrice, threshold);
    }

    public static class ImportResult {
        public final int successCount;
        public final List<String> errors;

        public ImportResult(int successCount, List<String> errors) {
            this.successCount = successCount;
            this.errors = errors;
        }

        public boolean hasErrors() {
            return !errors.isEmpty();
        }
    }
}
