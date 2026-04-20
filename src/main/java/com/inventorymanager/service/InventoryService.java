package com.inventorymanager.service;

import com.inventorymanager.db.ItemDAO;
import com.inventorymanager.db.TransactionDAO;
import com.inventorymanager.model.Item;
import com.inventorymanager.model.Transaction;
import com.inventorymanager.model.User;

import java.util.List;

public class InventoryService {

    private final ItemDAO itemDAO;
    private final TransactionDAO transactionDAO;

    public InventoryService(ItemDAO itemDAO, TransactionDAO transactionDAO) {
        this.itemDAO = itemDAO;
        this.transactionDAO = transactionDAO;
    }

    public Item addItem(Item item, User actor) {
        if (itemDAO.findBySku(item.getSku()).isPresent()) {
            throw new IllegalArgumentException("SKU already exists: " + item.getSku());
        }
        itemDAO.insert(item);
        log(item.getId(), actor.getId(), Transaction.Action.ADD,
                item.getQuantity(), 0, item.getQuantity(), "Item created");
        return item;
    }

    public Item updateItem(Item item, User actor) {
        Item existing = itemDAO.findById(item.getId())
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + item.getId()));

        int qtyBefore = existing.getQuantity();
        int qtyAfter = item.getQuantity();
        int delta = qtyAfter - qtyBefore;

        itemDAO.update(item);

        Transaction.Action action = (delta != 0)
                ? Transaction.Action.QUANTITY_CHANGE
                : Transaction.Action.UPDATE;
        log(item.getId(), actor.getId(), action, delta, qtyBefore, qtyAfter, null);
        return item;
    }

    public void updateQuantity(int itemId, int newQuantity, User actor) {
        Item item = itemDAO.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));
        int before = item.getQuantity();
        item.setQuantity(newQuantity);
        itemDAO.update(item);
        log(itemId, actor.getId(), Transaction.Action.QUANTITY_CHANGE,
                newQuantity - before, before, newQuantity, null);
    }

    public void deleteItem(int itemId, User actor) {
        Item item = itemDAO.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));
        itemDAO.softDelete(itemId);
        log(itemId, actor.getId(), Transaction.Action.DELETE,
                0, item.getQuantity(), item.getQuantity(), "Item deleted");
    }

    public Item getById(int id) {
        return itemDAO.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + id));
    }

    public Item getBySku(String sku) {
        return itemDAO.findBySku(sku)
                .orElseThrow(() -> new IllegalArgumentException("SKU not found: " + sku));
    }

    public List<Item> getAllItems() {
        return itemDAO.findAll();
    }

    public List<Item> getAllItems(boolean includeDeleted) {
        return itemDAO.findAll(includeDeleted);
    }

    public List<Item> getByCategory(int categoryId) {
        return itemDAO.findByCategory(categoryId);
    }

    public List<Item> getLowStockItems() {
        return itemDAO.findLowStock();
    }

    public List<Item> search(String query) {
        return itemDAO.search(query);
    }

    private void log(int itemId, int userId, Transaction.Action action,
                     int delta, int before, int after, String note) {
        transactionDAO.insert(new Transaction(itemId, userId, action, delta, before, after, note));
    }
}
