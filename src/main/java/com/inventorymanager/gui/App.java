package com.inventorymanager.gui;

import com.inventorymanager.model.User;
import com.inventorymanager.service.AuthService;
import javafx.application.Application;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        AppContext ctx = new AppContext();
        ensureAdminExists(ctx);
        SceneManager sceneManager = new SceneManager(stage, ctx);
        sceneManager.showLogin();
        stage.show();
    }

    private void ensureAdminExists(AppContext ctx) {
        if (ctx.userDAO.findAll().isEmpty()) {
            ctx.authService.createFirstAdmin("admin", "admin");
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
