package com.inventorymanager.gui;

import com.inventorymanager.gui.controllers.*;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class SceneManager {

    private final Stage stage;
    private final AppContext ctx;

    public SceneManager(Stage stage, AppContext ctx) {
        this.stage = stage;
        this.ctx = ctx;
    }

    public void showLogin() {
        LoginController controller = new LoginController();
        Parent root = load("/com/inventorymanager/gui/views/login.fxml", controller);
        controller.setup(ctx, this);
        setScene(root, 480, 560);
        stage.setTitle("InventoryManager - Sign In");
        stage.setResizable(false);
    }

    public void showMain() {
        MainController controller = new MainController();
        Parent root = load("/com/inventorymanager/gui/views/main.fxml", controller);
        controller.setup(ctx, this);
        setScene(root, 1200, 750);
        String username = ctx.authService.getCurrentUser().getUsername();
        stage.setTitle("InventoryManager - " + username);
        stage.setResizable(true);
        stage.setMinWidth(900);
        stage.setMinHeight(600);
    }

    private Parent load(String fxmlPath, Object controller) {
        try {
            URL url = getClass().getResource(fxmlPath);
            if (url == null) throw new IllegalStateException("FXML not found: " + fxmlPath);
            FXMLLoader loader = new FXMLLoader(url);
            loader.setController(controller);
            return loader.load();
        } catch (IOException e) {
            throw new RuntimeException("Failed to load FXML: " + fxmlPath, e);
        }
    }

    private void setScene(Parent root, double width, double height) {
        if (stage.getScene() == null) {
            stage.setScene(new Scene(root, width, height));
        } else {
            stage.getScene().setRoot(root);
            stage.setWidth(width);
            stage.setHeight(height);
        }
        stage.centerOnScreen();
    }

    public Stage getStage() { return stage; }
    public AppContext getCtx() { return ctx; }
}
