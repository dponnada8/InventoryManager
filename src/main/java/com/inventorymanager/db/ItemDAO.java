package com.inventorymanager.db;

import com.inventorymanager.model.Item;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ItemDAO {

    private final DatabaseManager db;

    public ItemDAO(DatabaseManager db) {
        this.db = db;
    }

    public int insert(Item item) {
        String sql = """
            INSERT INTO items (sku, name, category_id, supplier_name, quantity,
                               unit_price, reorder_threshold, deleted)
            VALUES (?, ?, ?, ?, ?, ?, ?, 0)
        """;
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, item.getSku());
            ps.setString(2, item.getName());
            setNullableInt(ps, 3, item.getCategoryId());
            ps.setString(4, item.getSupplierName());
            ps.setInt(5, item.getQuantity());
            ps.setDouble(6, item.getUnitPrice());
            ps.setInt(7, item.getReorderThreshold());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                int id = keys.getInt(1);
                item.setId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert item", e);
        }
    }

    public Optional<Item> findById(int id) {
        String sql = baseSelect() + " WHERE i.id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find item by id", e);
        }
        return Optional.empty();
    }

    public Optional<Item> findBySku(String sku) {
        String sql = baseSelect() + " WHERE i.sku = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sku);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find item by SKU", e);
        }
        return Optional.empty();
    }

    public List<Item> findAll() {
        return findAll(false);
    }

    public List<Item> findAll(boolean includeDeleted) {
        String sql = baseSelect() + (includeDeleted ? "" : " WHERE i.deleted = 0") + " ORDER BY i.name";
        List<Item> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            throw new RuntimeException("Failed to list items", e);
        }
        return list;
    }

    public List<Item> findByCategory(int categoryId) {
        String sql = baseSelect() + " WHERE i.deleted = 0 AND i.category_id = ? ORDER BY i.name";
        List<Item> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find items by category", e);
        }
        return list;
    }

    public List<Item> findLowStock() {
        String sql = baseSelect() + " WHERE i.deleted = 0 AND i.quantity <= i.reorder_threshold ORDER BY i.quantity";
        List<Item> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find low-stock items", e);
        }
        return list;
    }

    public List<Item> search(String query) {
        String like = "%" + query.toLowerCase() + "%";
        String sql = baseSelect() + """
             WHERE i.deleted = 0
               AND (LOWER(i.name) LIKE ? OR LOWER(i.sku) LIKE ? OR LOWER(c.name) LIKE ?)
             ORDER BY i.name
        """;
        List<Item> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to search items", e);
        }
        return list;
    }

    public void update(Item item) {
        String sql = """
            UPDATE items SET name = ?, category_id = ?, supplier_name = ?, quantity = ?,
                             unit_price = ?, reorder_threshold = ?,
                             updated_at = datetime('now')
            WHERE id = ?
        """;
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, item.getName());
            setNullableInt(ps, 2, item.getCategoryId());
            ps.setString(3, item.getSupplierName());
            ps.setInt(4, item.getQuantity());
            ps.setDouble(5, item.getUnitPrice());
            ps.setInt(6, item.getReorderThreshold());
            ps.setInt(7, item.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update item", e);
        }
    }

    public void softDelete(int id) {
        String sql = "UPDATE items SET deleted = 1, updated_at = datetime('now') WHERE id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to soft-delete item", e);
        }
    }

    private String baseSelect() {
        return """
            SELECT i.*, c.name AS category_name
            FROM items i
            LEFT JOIN categories c ON i.category_id = c.id
        """;
    }

    private void setNullableInt(PreparedStatement ps, int index, int value) throws SQLException {
        if (value == 0) ps.setNull(index, Types.INTEGER);
        else ps.setInt(index, value);
    }

    private Item map(ResultSet rs) throws SQLException {
        Item item = new Item();
        item.setId(rs.getInt("id"));
        item.setSku(rs.getString("sku"));
        item.setName(rs.getString("name"));
        item.setCategoryId(rs.getInt("category_id"));
        item.setSupplierName(rs.getString("supplier_name"));
        item.setQuantity(rs.getInt("quantity"));
        item.setUnitPrice(rs.getDouble("unit_price"));
        item.setReorderThreshold(rs.getInt("reorder_threshold"));
        item.setDeleted(rs.getInt("deleted") == 1);
        item.setCategoryName(rs.getString("category_name"));
        String createdAt = rs.getString("created_at");
        if (createdAt != null) item.setCreatedAt(LocalDateTime.parse(createdAt.replace(" ", "T")));
        String updatedAt = rs.getString("updated_at");
        if (updatedAt != null) item.setUpdatedAt(LocalDateTime.parse(updatedAt.replace(" ", "T")));
        return item;
    }
}
