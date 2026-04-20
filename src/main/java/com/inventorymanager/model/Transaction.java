package com.inventorymanager.model;

import java.time.LocalDateTime;

public class Transaction {

    public enum Action { ADD, UPDATE, DELETE, QUANTITY_CHANGE }

    private int id;
    private int itemId;
    private int userId;
    private Action action;
    private int quantityDelta;
    private int quantityBefore;
    private int quantityAfter;
    private String note;
    private LocalDateTime timestamp;

    private String itemSku;
    private String itemName;
    private String username;

    public Transaction() {}

    public Transaction(int itemId, int userId, Action action,
                       int quantityDelta, int quantityBefore, int quantityAfter, String note) {
        this.itemId = itemId;
        this.userId = userId;
        this.action = action;
        this.quantityDelta = quantityDelta;
        this.quantityBefore = quantityBefore;
        this.quantityAfter = quantityAfter;
        this.note = note;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public Action getAction() { return action; }
    public void setAction(Action action) { this.action = action; }

    public int getQuantityDelta() { return quantityDelta; }
    public void setQuantityDelta(int quantityDelta) { this.quantityDelta = quantityDelta; }

    public int getQuantityBefore() { return quantityBefore; }
    public void setQuantityBefore(int quantityBefore) { this.quantityBefore = quantityBefore; }

    public int getQuantityAfter() { return quantityAfter; }
    public void setQuantityAfter(int quantityAfter) { this.quantityAfter = quantityAfter; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public String getItemSku() { return itemSku; }
    public void setItemSku(String itemSku) { this.itemSku = itemSku; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    @Override
    public String toString() {
        return "Transaction{id=" + id + ", itemId=" + itemId + ", action=" + action
                + ", delta=" + quantityDelta + ", timestamp=" + timestamp + "}";
    }
}
