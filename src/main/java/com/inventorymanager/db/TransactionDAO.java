package com.inventorymanager.db;

import com.inventorymanager.model.Transaction;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TransactionDAO {

    private final DatabaseManager db;

    public TransactionDAO(DatabaseManager db) {
        this.db = db;
    }

    public int insert(Transaction tx) {
        String sql = """
            INSERT INTO transactions
                (item_id, user_id, action, quantity_delta, quantity_before, quantity_after, note)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """;
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, tx.getItemId());
            ps.setInt(2, tx.getUserId());
            ps.setString(3, tx.getAction().name());
            ps.setInt(4, tx.getQuantityDelta());
            ps.setInt(5, tx.getQuantityBefore());
            ps.setInt(6, tx.getQuantityAfter());
            ps.setString(7, tx.getNote());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                int id = keys.getInt(1);
                tx.setId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert transaction", e);
        }
    }

    public List<Transaction> findAll() {
        String sql = baseSelect() + " ORDER BY t.timestamp DESC";
        return query(sql);
    }

    public List<Transaction> findByItemId(int itemId) {
        String sql = baseSelect() + " WHERE t.item_id = ? ORDER BY t.timestamp DESC";
        return queryWithInt(sql, itemId);
    }

    public List<Transaction> findByUserId(int userId) {
        String sql = baseSelect() + " WHERE t.user_id = ? ORDER BY t.timestamp DESC";
        return queryWithInt(sql, userId);
    }

    public List<Transaction> findByDateRange(LocalDateTime start, LocalDateTime end) {
        String sql = baseSelect() + " WHERE t.timestamp BETWEEN ? AND ? ORDER BY t.timestamp DESC";
        List<Transaction> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, start.toString().replace("T", " "));
            ps.setString(2, end.toString().replace("T", " "));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find transactions by date range", e);
        }
        return list;
    }

    public List<Transaction> findByAction(Transaction.Action action) {
        String sql = baseSelect() + " WHERE t.action = ? ORDER BY t.timestamp DESC";
        List<Transaction> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, action.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find transactions by action", e);
        }
        return list;
    }

    private List<Transaction> query(String sql) {
        List<Transaction> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query transactions", e);
        }
        return list;
    }

    private List<Transaction> queryWithInt(String sql, int param) {
        List<Transaction> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query transactions", e);
        }
        return list;
    }

    private String baseSelect() {
        return """
            SELECT t.*, i.sku AS item_sku, i.name AS item_name, u.username
            FROM transactions t
            JOIN items i ON t.item_id = i.id
            JOIN users u ON t.user_id = u.id
        """;
    }

    private Transaction map(ResultSet rs) throws SQLException {
        Transaction tx = new Transaction();
        tx.setId(rs.getInt("id"));
        tx.setItemId(rs.getInt("item_id"));
        tx.setUserId(rs.getInt("user_id"));
        tx.setAction(Transaction.Action.valueOf(rs.getString("action")));
        tx.setQuantityDelta(rs.getInt("quantity_delta"));
        tx.setQuantityBefore(rs.getInt("quantity_before"));
        tx.setQuantityAfter(rs.getInt("quantity_after"));
        tx.setNote(rs.getString("note"));
        tx.setItemSku(rs.getString("item_sku"));
        tx.setItemName(rs.getString("item_name"));
        tx.setUsername(rs.getString("username"));
        String ts = rs.getString("timestamp");
        if (ts != null) tx.setTimestamp(LocalDateTime.parse(ts.replace(" ", "T")));
        return tx;
    }
}
