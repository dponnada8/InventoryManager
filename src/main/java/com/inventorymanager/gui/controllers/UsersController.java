package com.inventorymanager.gui.controllers;

import com.inventorymanager.gui.AppContext;
import com.inventorymanager.model.User;
import com.inventorymanager.service.AuthService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class UsersController {

    @FXML private TextField searchField;
    @FXML private TableView<User> table;
    @FXML private TableColumn<User, String> colUsername;
    @FXML private TableColumn<User, String> colRole;
    @FXML private TableColumn<User, String> colStatus;
    @FXML private TableColumn<User, String> colCreated;
    @FXML private TableColumn<User, String> colActions;
    @FXML private Label statusLabel;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy");

    private AppContext ctx;
    private final ObservableList<User> users = FXCollections.observableArrayList();
    private FilteredList<User> filtered;

    public void setup(AppContext ctx) {
        this.ctx = ctx;
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        setupColumns();
        setupSearch();
        refresh();
    }

    private void setupColumns() {
        colUsername.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUsername()));

        colRole.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRole().name()));
        colRole.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) { setGraphic(null); return; }
                Label badge = new Label(val);
                badge.getStyleClass().add("ADMIN".equals(val) ? "badge-admin" : "badge-ok");
                setGraphic(badge);
                setText(null);
            }
        });

        colStatus.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().isActive() ? "Active" : "Inactive"));
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) { setGraphic(null); return; }
                Label badge = new Label(val);
                badge.getStyleClass().add("Active".equals(val) ? "badge-ok" : "badge-low");
                setGraphic(badge);
                setText(null);
            }
        });

        colCreated.setCellValueFactory(c -> {
            var ts = c.getValue().getCreatedAt();
            return new SimpleStringProperty(ts != null ? ts.format(DATE_FMT) : "");
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnPwd    = new Button("Change Password");
            private final Button btnToggle = new Button();
            private final HBox   box       = new HBox(6, btnPwd, btnToggle);

            {
                btnPwd.getStyleClass().add("btn-secondary");
                btnPwd.setPadding(new Insets(3, 8, 3, 8));
                btnToggle.setPadding(new Insets(3, 8, 3, 8));

                btnPwd.setOnAction(e -> {
                    User u = getTableView().getItems().get(getIndex());
                    showChangePasswordDialog(u);
                });
                btnToggle.setOnAction(e -> {
                    User u = getTableView().getItems().get(getIndex());
                    handleToggleActive(u);
                });
            }

            @Override protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                if (empty) { setGraphic(null); return; }
                User u = getTableView().getItems().get(getIndex());
                boolean isSelf = u.getId() == ctx.authService.getCurrentUser().getId();

                btnToggle.setText(u.isActive() ? "Deactivate" : "Reactivate");
                btnToggle.getStyleClass().removeAll("btn-danger", "btn-secondary");
                btnToggle.getStyleClass().add(u.isActive() ? "btn-danger" : "btn-secondary");
                btnToggle.setDisable(isSelf);
                btnToggle.setTooltip(isSelf
                        ? new Tooltip("You cannot deactivate your own account")
                        : null);

                setGraphic(box);
            }
        });
    }

    private void setupSearch() {
        filtered = new FilteredList<>(users, p -> true);
        table.setItems(filtered);
        searchField.textProperty().addListener((o, old, v) -> {
            String lower = v.trim().toLowerCase();
            filtered.setPredicate(u -> lower.isEmpty()
                    || u.getUsername().toLowerCase().contains(lower)
                    || u.getRole().name().toLowerCase().contains(lower));
            updateStatus();
        });
    }

    private void refresh() {
        users.setAll(ctx.authService.getAllUsers());
        updateStatus();
    }

    @FXML
    private void handleAdd() {
        showAddUserDialog();
    }

    private void showAddUserDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Add User");
        dialog.setHeaderText("Create a new account");

        ButtonType okBtn = new ButtonType("Create", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(okBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");
        PasswordField confirmField = new PasswordField();
        confirmField.setPromptText("Confirm password");
        ComboBox<User.Role> roleBox = new ComboBox<>(
                FXCollections.observableArrayList(User.Role.values()));
        roleBox.setValue(User.Role.STAFF);

        grid.add(new Label("Username:"), 0, 0);  grid.add(usernameField, 1, 0);
        grid.add(new Label("Password:"), 0, 1);  grid.add(passwordField, 1, 1);
        grid.add(new Label("Confirm:"),  0, 2);  grid.add(confirmField,  1, 2);
        grid.add(new Label("Role:"),     0, 3);  grid.add(roleBox,       1, 3);

        dialog.getDialogPane().setContent(grid);

        dialog.getDialogPane().lookupButton(okBtn).addEventFilter(
                javafx.event.ActionEvent.ACTION, e -> {
                    String username = usernameField.getText().trim();
                    String password = passwordField.getText();
                    String confirm  = confirmField.getText();

                    if (username.isEmpty()) {
                        e.consume();
                        showError("Username is required.");
                        return;
                    }
                    if (password.length() < 4) {
                        e.consume();
                        showError("Password must be at least 4 characters.");
                        return;
                    }
                    if (!password.equals(confirm)) {
                        e.consume();
                        showError("Passwords do not match.");
                        return;
                    }
                    if (ctx.authService.findByUsername(username).isPresent()) {
                        e.consume();
                        showError("Username \"" + username + "\" is already taken.");
                    }
                });

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == okBtn) {
            try {
                ctx.authService.createUser(
                        usernameField.getText().trim(),
                        passwordField.getText(),
                        roleBox.getValue());
                refresh();
            } catch (Exception ex) {
                showError("Could not create user: " + ex.getMessage());
            }
        }
    }

    private void showChangePasswordDialog(User target) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Change Password");
        dialog.setHeaderText("Set new password for: " + target.getUsername());

        ButtonType okBtn = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(okBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        PasswordField newPwd  = new PasswordField();
        newPwd.setPromptText("New password");
        PasswordField confirm = new PasswordField();
        confirm.setPromptText("Confirm password");

        grid.add(new Label("New password:"), 0, 0);  grid.add(newPwd,  1, 0);
        grid.add(new Label("Confirm:"),      0, 1);  grid.add(confirm, 1, 1);
        dialog.getDialogPane().setContent(grid);

        dialog.getDialogPane().lookupButton(okBtn).addEventFilter(
                javafx.event.ActionEvent.ACTION, e -> {
                    if (newPwd.getText().length() < 4) {
                        e.consume();
                        showError("Password must be at least 4 characters.");
                        return;
                    }
                    if (!newPwd.getText().equals(confirm.getText())) {
                        e.consume();
                        showError("Passwords do not match.");
                    }
                });

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == okBtn) {
            try {
                ctx.authService.changePassword(target.getId(), newPwd.getText());
                refresh();
            } catch (Exception ex) {
                showError("Could not change password: " + ex.getMessage());
            }
        }
    }

    private void handleToggleActive(User target) {
        boolean willDeactivate = target.isActive();
        String action = willDeactivate ? "deactivate" : "reactivate";

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm");
        confirm.setHeaderText(null);
        confirm.setContentText("Are you sure you want to " + action
                + " user \"" + target.getUsername() + "\"?");

        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                try {
                    ctx.authService.setUserActive(target.getId(), !target.isActive());
                    refresh();
                } catch (Exception ex) {
                    showError("Could not " + action + " user: " + ex.getMessage());
                }
            }
        });
    }

    private void updateStatus() {
        int total  = users.size();
        int active = (int) users.stream().filter(User::isActive).count();
        statusLabel.setText(filtered.size() + " user" + (filtered.size() == 1 ? "" : "s")
                + " | " + active + " active | " + (total - active) + " inactive");
    }

    private void showError(String msg) {
        new Alert(Alert.AlertType.ERROR, msg).showAndWait();
    }
}
