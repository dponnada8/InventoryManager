package com.inventorymanager.gui.controllers;

import com.inventorymanager.gui.AppContext;
import com.inventorymanager.model.Category;
import com.inventorymanager.model.Item;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.util.List;
import java.util.Optional;

public class AddEditItemDialog extends Dialog<Item> {

    private final TextField skuField       = new TextField();
    private final TextField nameField      = new TextField();
    private final ComboBox<String> catBox  = new ComboBox<>();
    private final TextField supplierField  = new TextField();
    private final TextField qtyField       = new TextField();
    private final TextField priceField     = new TextField();
    private final TextField thresholdField = new TextField();

    private final AppContext ctx;
    private final Item existing;

    public AddEditItemDialog(AppContext ctx, Item existing) {
        this.ctx = ctx;
        this.existing = existing;

        setTitle(existing == null ? "Add Item" : "Edit Item");
        setHeaderText(existing == null ? "Enter details for the new item." : "Update item details.");

        ButtonType saveType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        getDialogPane().setContent(buildForm());
        getDialogPane().setPrefWidth(440);

        if (existing != null) populate(existing);

        setResultConverter(btn -> {
            if (btn == saveType) return buildResult();
            return null;
        });

        Button saveButton = (Button) getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            String error = validate();
            if (error != null) {
                e.consume();
                new Alert(Alert.AlertType.WARNING, error).showAndWait();
            }
        });
    }

    private GridPane buildForm() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(4, 0, 4, 0));

        List<String> catNames = ctx.categoryDAO.findAll().stream()
                .map(Category::getName).toList();
        catBox.getItems().setAll(catNames);
        catBox.setEditable(true);
        catBox.setPromptText("Select or type category");

        skuField.setPromptText("e.g. SKU-001");
        nameField.setPromptText("Product name");
        supplierField.setPromptText("Supplier name (optional)");
        qtyField.setPromptText("0");
        priceField.setPromptText("0.00");
        thresholdField.setPromptText("0");

        if (existing != null) skuField.setEditable(false);

        int row = 0;
        grid.add(label("SKU *"),            0, row); grid.add(skuField,       1, row++);
        grid.add(label("Name *"),           0, row); grid.add(nameField,      1, row++);
        grid.add(label("Category"),         0, row); grid.add(catBox,         1, row++);
        grid.add(label("Supplier"),         0, row); grid.add(supplierField,  1, row++);
        grid.add(label("Quantity *"),       0, row); grid.add(qtyField,       1, row++);
        grid.add(label("Unit Price *"),     0, row); grid.add(priceField,     1, row++);
        grid.add(label("Reorder Threshold"),0, row); grid.add(thresholdField, 1, row);

        for (var node : new javafx.scene.Node[]{
                skuField, nameField, catBox, supplierField, qtyField, priceField, thresholdField}) {
            GridPane.setHgrow(node, javafx.scene.layout.Priority.ALWAYS);
        }

        return grid;
    }

    private void populate(Item item) {
        skuField.setText(item.getSku());
        nameField.setText(item.getName());
        if (item.getCategoryName() != null) catBox.setValue(item.getCategoryName());
        if (item.getSupplierName() != null) supplierField.setText(item.getSupplierName());
        qtyField.setText(String.valueOf(item.getQuantity()));
        priceField.setText(String.valueOf(item.getUnitPrice()));
        thresholdField.setText(String.valueOf(item.getReorderThreshold()));
    }

    private String validate() {
        if (skuField.getText().trim().isEmpty()) return "SKU is required.";
        if (nameField.getText().trim().isEmpty()) return "Name is required.";
        try { Integer.parseInt(qty()); } catch (NumberFormatException e) { return "Quantity must be a whole number."; }
        try { Double.parseDouble(price()); } catch (NumberFormatException e) { return "Unit price must be a number."; }
        if (!thresholdField.getText().trim().isEmpty()) {
            try { Integer.parseInt(thresholdField.getText().trim()); }
            catch (NumberFormatException e) { return "Reorder threshold must be a whole number."; }
        }
        return null;
    }

    private Item buildResult() {
        int categoryId = resolveCategoryId();
        int qty = Integer.parseInt(qty());
        double price = Double.parseDouble(price());
        int threshold = thresholdField.getText().trim().isEmpty() ? 0
                : Integer.parseInt(thresholdField.getText().trim());
        String supplier = supplierField.getText().trim().isEmpty() ? null : supplierField.getText().trim();

        Item item = existing != null ? existing : new Item();
        item.setSku(skuField.getText().trim());
        item.setName(nameField.getText().trim());
        item.setCategoryId(categoryId);
        item.setSupplierName(supplier);
        item.setQuantity(qty);
        item.setUnitPrice(price);
        item.setReorderThreshold(threshold);
        return item;
    }

    private int resolveCategoryId() {
        String catName = catBox.getValue();
        if (catName == null || catName.trim().isEmpty()) return 0;
        catName = catName.trim();
        Optional<Category> existing = ctx.categoryDAO.findByName(catName);
        if (existing.isPresent()) return existing.get().getId();
        Category newCat = new Category(catName, null);
        return ctx.categoryDAO.insert(newCat);
    }

    private String qty()   { return qtyField.getText().trim().isEmpty() ? "0" : qtyField.getText().trim(); }
    private String price() { return priceField.getText().trim().isEmpty() ? "0" : priceField.getText().trim(); }

    private Label label(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        return l;
    }
}
