package com.inventorymanager.gui;

import com.inventorymanager.db.*;
import com.inventorymanager.service.*;

public class AppContext {

    public final DatabaseManager db;
    public final CategoryDAO categoryDAO;
    public final ItemDAO itemDAO;
    public final TransactionDAO transactionDAO;
    public final UserDAO userDAO;
    public final AuthService authService;
    public final InventoryService inventoryService;
    public final ReportService reportService;
    public final ImportExportService importExportService;

    public AppContext() {
        db = DatabaseManager.getInstance();
        db.initSchema();

        categoryDAO = new CategoryDAO(db);
        itemDAO = new ItemDAO(db);
        transactionDAO = new TransactionDAO(db);
        userDAO = new UserDAO(db);

        authService = new AuthService(userDAO);
        inventoryService = new InventoryService(itemDAO, transactionDAO);
        reportService = new ReportService(itemDAO, transactionDAO);
        importExportService = new ImportExportService(inventoryService);
    }
}
