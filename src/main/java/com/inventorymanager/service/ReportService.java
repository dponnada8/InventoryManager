package com.inventorymanager.service;

import com.inventorymanager.db.ItemDAO;
import com.inventorymanager.db.TransactionDAO;
import com.inventorymanager.model.Item;
import com.inventorymanager.model.Transaction;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class ReportService {

    private final ItemDAO itemDAO;
    private final TransactionDAO transactionDAO;

    public ReportService(ItemDAO itemDAO, TransactionDAO transactionDAO) {
        this.itemDAO = itemDAO;
        this.transactionDAO = transactionDAO;
    }

    public InventorySummary getInventorySummary() {
        List<Item> items = itemDAO.findAll();
        int totalItems = items.size();
        double totalValue = items.stream().mapToDouble(Item::getTotalValue).sum();
        int lowStockCount = (int) items.stream().filter(Item::isLowStock).count();

        Map<String, Long> byCategory = items.stream()
                .collect(Collectors.groupingBy(
                        i -> i.getCategoryName() != null ? i.getCategoryName() : "Uncategorized",
                        Collectors.counting()));

        Map<String, Double> valueByCategory = items.stream()
                .collect(Collectors.groupingBy(
                        i -> i.getCategoryName() != null ? i.getCategoryName() : "Uncategorized",
                        Collectors.summingDouble(Item::getTotalValue)));

        return new InventorySummary(totalItems, totalValue, lowStockCount, byCategory, valueByCategory);
    }

    public List<Transaction> getStockMovement(LocalDateTime start, LocalDateTime end) {
        return transactionDAO.findByDateRange(start, end);
    }

    public List<Item> getLowStockReport() {
        return itemDAO.findLowStock();
    }

    public List<Item> getTopItemsByValue(int limit) {
        return itemDAO.findAll().stream()
                .sorted(Comparator.comparingDouble(Item::getTotalValue).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    public List<Transaction> getFullHistory() {
        return transactionDAO.findAll();
    }

    public List<Transaction> getHistoryByItem(int itemId) {
        return transactionDAO.findByItemId(itemId);
    }

    public List<Transaction> getHistoryByUser(int userId) {
        return transactionDAO.findByUserId(userId);
    }

    public static class InventorySummary {
        public final int totalItems;
        public final double totalValue;
        public final int lowStockCount;
        public final Map<String, Long> itemCountByCategory;
        public final Map<String, Double> valueByCategoryCategory;

        public InventorySummary(int totalItems, double totalValue, int lowStockCount,
                                Map<String, Long> itemCountByCategory,
                                Map<String, Double> valueByCategoryCategory) {
            this.totalItems = totalItems;
            this.totalValue = totalValue;
            this.lowStockCount = lowStockCount;
            this.itemCountByCategory = itemCountByCategory;
            this.valueByCategoryCategory = valueByCategoryCategory;
        }
    }
}
