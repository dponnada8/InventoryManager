package com.inventorymanager.gui.controllers;

import com.inventorymanager.gui.AppContext;
import com.inventorymanager.gui.SceneManager;
import com.inventorymanager.model.User;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

public class MainController {

    @FXML private StackPane contentArea;
    @FXML private Button btnDashboard;
    @FXML private Button btnInventory;
    @FXML private Button btnHistory;
    @FXML private Button btnAlerts;
    @FXML private Button btnReports;
    @FXML private Button btnUsers;
    @FXML private Label adminSection;
    @FXML private Label usernameLabel;
    @FXML private Label roleLabel;

    private AppContext ctx;
    private SceneManager sceneManager;
    private Button activeNavButton;

    private List<Button> navButtons;

    public void setup(AppContext ctx, SceneManager sceneManager) {
        this.ctx = ctx;
        this.sceneManager = sceneManager;

        navButtons = List.of(btnDashboard, btnInventory, btnHistory, btnAlerts, btnReports, btnUsers);

        User user = ctx.authService.getCurrentUser();
        usernameLabel.setText(user.getUsername());
        roleLabel.setText(user.getRole().name());

        if (!user.isAdmin()) {
            adminSection.setVisible(false);
            adminSection.setManaged(false);
            btnUsers.setVisible(false);
            btnUsers.setManaged(false);
        }

        showDashboard();
    }

    @FXML private void showDashboard() {
        DashboardController c = new DashboardController();
        loadView("/com/inventorymanager/gui/views/dashboard.fxml", c, btnDashboard);
        c.setup(ctx);
    }

    @FXML private void showInventory() {
        InventoryController c = new InventoryController();
        loadView("/com/inventorymanager/gui/views/inventory.fxml", c, btnInventory);
        c.setup(ctx);
    }

    @FXML private void showHistory() {
        HistoryController c = new HistoryController();
        loadView("/com/inventorymanager/gui/views/history.fxml", c, btnHistory);
        c.setup(ctx);
    }

    @FXML private void showAlerts() {
        AlertsController c = new AlertsController();
        loadView("/com/inventorymanager/gui/views/alerts.fxml", c, btnAlerts);
        c.setup(ctx);
    }

    @FXML private void showReports() {
        ReportsController c = new ReportsController();
        loadView("/com/inventorymanager/gui/views/reports.fxml", c, btnReports);
        c.setup(ctx);
    }

    @FXML private void showUsers() {
        UsersController c = new UsersController();
        loadView("/com/inventorymanager/gui/views/users.fxml", c, btnUsers);
        c.setup(ctx);
    }

    @FXML private void handleLogout() {
        ctx.authService.logout();
        sceneManager.showLogin();
    }

    private void loadView(String fxmlPath, Object controller, Button navButton) {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                    getClass().getResource(fxmlPath));
            loader.setController(controller);
            Node view = loader.load();
            contentArea.getChildren().setAll(view);
            setActive(navButton);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load view: " + fxmlPath, e);
        }
    }

    private void setActive(Button button) {
        if (activeNavButton != null) {
            activeNavButton.getStyleClass().remove("nav-button-active");
        }
        button.getStyleClass().add("nav-button-active");
        activeNavButton = button;
    }
}
