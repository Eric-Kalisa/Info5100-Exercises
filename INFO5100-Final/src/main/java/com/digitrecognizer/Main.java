package com.digitrecognizer;

import com.digitrecognizer.ui.MainWindow;
import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        MainWindow window = new MainWindow(stage);

        // Observer demo: log every prediction result to the console
        window.addPredictionListener(event ->
            System.out.printf("[Prediction] digit=%d  confidence=%.2f%%%n",
                event.getResult().getPredictedDigit(),
                event.getResult().getTopConfidence() * 100));

        window.initialize();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
