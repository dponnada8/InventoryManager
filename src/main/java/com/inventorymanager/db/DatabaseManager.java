package com.inventorymanager.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {

    private static DatabaseManager instance;
    private final String url;

    private DatabaseManager(String dbPath) {
        this.url = "jdbc:sqlite:" + dbPath;
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager("inventorymanager.db");
        }
        return instance;
    }

    public static synchronized void init(String dbPath) {
        instance = new DatabaseManager(dbPath);
    }

    public static synchronized void reset() {
        instance = null;
    }

    public Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(url);
        conn.createStatement().execute("PRAGMA foreign_keys = ON");
        return conn;
    }

    public void initSchema() {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS users (
                    id              INTEGER PRIMARY KEY AUTOINCREMENT,
                    username        TEXT    NOT NULL UNIQUE,
                    password_hash   TEXT    NOT NULL,
                    role            TEXT    NOT NULL DEFAULT 'STAFF',
                    created_at      TEXT    NOT NULL DEFAULT (datetime('now')),
                    active          INTEGER NOT NULL DEFAULT 1
                )
            """);

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS categories (
                    id          INTEGER PRIMARY KEY AUTOINCREMENT,
                    name        TEXT NOT NULL UNIQUE,
                    description TEXT
                )
            """);

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS items (
                    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
                    sku                 TEXT    NOT NULL UNIQUE,
                    name                TEXT    NOT NULL,
                    category_id         INTEGER,
                    supplier_name       TEXT,
                    quantity            INTEGER NOT NULL DEFAULT 0,
                    unit_price          REAL    NOT NULL DEFAULT 0.0,
                    reorder_threshold   INTEGER NOT NULL DEFAULT 0,
                    deleted             INTEGER NOT NULL DEFAULT 0,
                    created_at          TEXT    NOT NULL DEFAULT (datetime('now')),
                    updated_at          TEXT    NOT NULL DEFAULT (datetime('now')),
                    FOREIGN KEY (category_id) REFERENCES categories(id)
                )
            """);

            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_items_sku      ON items(sku)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_items_category  ON items(category_id)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_items_deleted   ON items(deleted)");

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS transactions (
                    id              INTEGER PRIMARY KEY AUTOINCREMENT,
                    item_id         INTEGER NOT NULL,
                    user_id         INTEGER NOT NULL,
                    action          TEXT    NOT NULL,
                    quantity_delta  INTEGER NOT NULL DEFAULT 0,
                    quantity_before INTEGER NOT NULL DEFAULT 0,
                    quantity_after  INTEGER NOT NULL DEFAULT 0,
                    note            TEXT,
                    timestamp       TEXT    NOT NULL DEFAULT (datetime('now')),
                    FOREIGN KEY (item_id) REFERENCES items(id),
                    FOREIGN KEY (user_id) REFERENCES users(id)
                )
            """);

            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_tx_item ON transactions(item_id)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_tx_user ON transactions(user_id)");

        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize database schema", e);
        }
    }
}
