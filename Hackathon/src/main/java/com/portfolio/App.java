package com.portfolio;

import com.portfolio.service.AlphaVantageService;
import com.portfolio.service.PortfolioService;
import com.portfolio.service.StorageService;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class App extends Application {

    public static StorageService    storage;
    public static AlphaVantageService api;
    public static PortfolioService  portfolio;

    private MainWindow mainWindow;

    @Override
    public void start(Stage stage) throws IOException {
        storage   = new StorageService();
        api       = new AlphaVantageService(storage);
        portfolio = new PortfolioService(storage, api);

        mainWindow = new MainWindow();
        javafx.scene.layout.BorderPane root = mainWindow.build();

        Scene scene = new Scene(root, 1360, 840);
        scene.getStylesheets().add(
            getClass().getResource("/styles.css").toExternalForm()
        );

        stage.setTitle("PortfolioIQ — Portfolio Manager");
        stage.setScene(scene);
        stage.setMinWidth(1024);
        stage.setMinHeight(680);
        stage.show();

        // Restore saved auto-refresh setting
        String savedInterval = storage.getSetting("refreshInterval", "Off");
        if (!savedInterval.equals("Off")) {
            int seconds = switch (savedInterval) {
                case "30 sec" -> 30;
                case "1 min"  -> 60;
                case "5 min"  -> 300;
                case "10 min" -> 600;
                case "30 min" -> 1800;
                default       -> 0;
            };
            if (seconds > 0)
                portfolio.scheduleAutoRefresh(seconds,
                    () -> javafx.application.Platform.runLater(() -> mainWindow.triggerRefresh(null)));
        }

        // Initial data refresh
        mainWindow.triggerRefresh(null);
    }

    @Override
    public void stop() {
        portfolio.shutdown();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
