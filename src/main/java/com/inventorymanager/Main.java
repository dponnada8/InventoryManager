package com.inventorymanager;

import com.inventorymanager.db.DatabaseManager;

public class Main {
    public static void main(String[] args) {
        DatabaseManager.getInstance().initSchema();
        System.out.println("InventoryManager started. GUI coming in Phase 3.");
    }
}
