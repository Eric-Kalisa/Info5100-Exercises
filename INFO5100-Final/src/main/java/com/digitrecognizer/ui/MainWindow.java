package com.digitrecognizer.ui;

import com.digitrecognizer.events.PredictionEvent;
import com.digitrecognizer.events.PredictionListener;
import com.digitrecognizer.exceptions.ModelLoadException;
import com.digitrecognizer.model.AutoencoderFilter;
import com.digitrecognizer.model.Classifier;
import com.digitrecognizer.model.ModelLoader;
import com.digitrecognizer.model.PredictionResult;
import com.digitrecognizer.preprocessing.MNISTPreprocessor;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.io.File;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Root JavaFX stage/scene. Wires together the canvas, chart, prediction label,
 * and background inference task. Implements the Observer broadcast point.
 */
public class MainWindow {

    private static final int    CANVAS_SIZE       = 280;
    private static final String MODEL_REL_PATH    = "src/main/resources/frozen_graph.pb";
    private static final String MODEL_CP_RESOURCE = "frozen_graph.pb";
    private static final String AE_REL_PATH       = "src/main/resources/autoencoder.pb";
    private static final String AE_CP_RESOURCE    = "autoencoder.pb";

    private final Stage stage;
    private final List<PredictionListener> listeners = new ArrayList<>();

    private DrawingCanvas    canvas;
    private ConfidenceChart  confidenceChart;
    private Label            predictionLabel;
    private Label            statusLabel;
    private Button           predictButton;
    private Classifier       classifier;
    private AutoencoderFilter autoencoderFilter;

    public MainWindow(Stage stage) {
        this.stage = stage;
    }

    /** Register an Observer to receive prediction results. */
    public void addPredictionListener(PredictionListener listener) {
        listeners.add(listener);
    }

    public void initialize() {
        loadModel();
        buildUI();
        stage.show();
    }

    // ── Model loading ────────────────────────────────────────────────────────

    private void loadModel() {
        try {
            classifier        = ModelLoader.getInstance().createClassifier(resolveModelPath());
            autoencoderFilter = ModelLoader.getInstance().getAutoencoderFilter(resolveAePath());
        } catch (ModelLoadException e) {
            showError("Model Load Error", e.getMessage());
            Platform.exit();
        }
    }

    private String resolveModelPath() {
        return resolvePath(MODEL_REL_PATH, MODEL_CP_RESOURCE);
    }

    private String resolveAePath() {
        return resolvePath(AE_REL_PATH, AE_CP_RESOURCE);
    }

    private String resolvePath(String relPath, String cpResource) {
        // 1. Relative to working directory (works with 'mvn javafx:run')
        File rel = new File(relPath);
        if (rel.exists()) return rel.getAbsolutePath();

        // 2. Classpath resource (works from a fat-jar)
        URL resource = getClass().getClassLoader().getResource(cpResource);
        if (resource != null) {
            try {
                return Paths.get(resource.toURI()).toString();
            } catch (URISyntaxException ignored) {}
        }

        // Fallback: let ModelLoader emit the actionable error message
        return relPath;
    }

    // ── UI construction ──────────────────────────────────────────────────────

    private void buildUI() {
        // ── Left panel: canvas ──
        canvas = new DrawingCanvas(CANVAS_SIZE, CANVAS_SIZE);
        canvas.setStyle("-fx-border-color: #aaa; -fx-border-width: 1;");

        Label canvasHint = bold("Draw a digit (0–9)", 13);
        VBox canvasPane = new VBox(6, canvasHint, canvas);
        canvasPane.setAlignment(Pos.CENTER);
        canvasPane.setPadding(new Insets(16));

        // ── Center panel: large prediction digit ──
        predictionLabel = new Label("?");
        predictionLabel.setFont(Font.font("System", FontWeight.BOLD, 80));
        predictionLabel.setMinWidth(110);
        predictionLabel.setAlignment(Pos.CENTER);

        VBox predPane = new VBox(4, bold("Prediction", 13), predictionLabel);
        predPane.setAlignment(Pos.CENTER);
        predPane.setPadding(new Insets(16));
        predPane.setMinWidth(130);

        // ── Right panel: confidence chart ──
        confidenceChart = new ConfidenceChart();
        VBox chartPane = new VBox(6, bold("Confidence Scores", 13), confidenceChart);
        chartPane.setAlignment(Pos.TOP_LEFT);
        chartPane.setPadding(new Insets(16));

        // ── Bottom bar: buttons + status ──
        predictButton = new Button("Predict");
        predictButton.setDefaultButton(true);
        predictButton.setFont(Font.font(13));
        predictButton.setPrefWidth(90);
        predictButton.setOnAction(e -> runPrediction());

        Button clearButton = new Button("Clear");
        clearButton.setFont(Font.font(13));
        clearButton.setPrefWidth(90);
        clearButton.setOnAction(e -> clearAll());

        statusLabel = new Label("Draw a digit then press Predict");
        statusLabel.setStyle("-fx-text-fill: #555;");

        HBox bottomBar = new HBox(12, predictButton, clearButton, statusLabel);
        bottomBar.setAlignment(Pos.CENTER_LEFT);
        bottomBar.setPadding(new Insets(10, 16, 14, 16));
        bottomBar.setStyle("-fx-border-color: #ddd; -fx-border-width: 1 0 0 0;");

        // ── Root layout ──
        HBox centerRow = new HBox(canvasPane, predPane, chartPane);
        centerRow.setAlignment(Pos.TOP_CENTER);

        BorderPane root = new BorderPane();
        root.setCenter(centerRow);
        root.setBottom(bottomBar);
        root.setStyle("-fx-background-color: #f4f4f4;");

        Scene scene = new Scene(root, 740, 430);
        stage.setTitle("Digit Recognizer — INFO5100 Final");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.setOnCloseRequest(e -> ModelLoader.getInstance().closeClassifier());
    }

    private Label bold(String text, int size) {
        Label l = new Label(text);
        l.setFont(Font.font("System", FontWeight.BOLD, size));
        return l;
    }

    // ── Prediction flow ──────────────────────────────────────────────────────

    private void runPrediction() {
        if (!canvas.hasDrawing()) {
            showInfo("Nothing to Predict", "Please draw a digit on the canvas first.");
            return;
        }

        WritableImage snapshot = canvas.snapshot();
        predictButton.setDisable(true);
        statusLabel.setText("Running inference…");

        Task<PredictionResult> task = new Task<>() {
            @Override
            protected PredictionResult call() throws Exception {
                float[] pixels = new MNISTPreprocessor().preprocess(snapshot);
                if (!autoencoderFilter.isDigit(pixels)) return null;
                return classifier.classify(snapshot);
            }
        };

        task.setOnSucceeded(e -> {
            PredictionResult result = task.getValue();
            if (result == null) {
                predictionLabel.setText("?");
                confidenceChart.reset();
                statusLabel.setText("Not a digit — please draw a single digit (0–9)");
                predictButton.setDisable(false);
                return;
            }
            if (result.getTopConfidence() <= 0.90f) {
                predictionLabel.setText("?");
                confidenceChart.update(result.getConfidenceScores(), result.getPredictedDigit());
                statusLabel.setText(String.format(
                    "Could not predict the digit (%.1f%% confidence). Please enter a number between 0–9",
                    result.getTopConfidence() * 100));
                predictButton.setDisable(false);
                return;
            }
            predictionLabel.setText(String.valueOf(result.getPredictedDigit()));
            confidenceChart.update(result.getConfidenceScores(), result.getPredictedDigit());
            statusLabel.setText(String.format(
                "Predicted: %d   (%.1f%% confidence)",
                result.getPredictedDigit(), result.getTopConfidence() * 100));
            predictButton.setDisable(false);
            fireListeners(new PredictionEvent(result));
        });

        task.setOnFailed(e -> {
            String msg = task.getException() != null
                ? task.getException().getMessage() : "Unknown error";
            statusLabel.setText("Error: " + msg);
            predictButton.setDisable(false);
            showError("Inference Error", "Prediction failed:\n" + msg);
        });

        Thread t = new Thread(task, "inference-thread");
        t.setDaemon(true);
        t.start();
    }

    private void clearAll() {
        canvas.clear();
        predictionLabel.setText("?");
        confidenceChart.reset();
        statusLabel.setText("Draw a digit then press Predict");
    }

    // ── Observer broadcast ───────────────────────────────────────────────────

    private void fireListeners(PredictionEvent event) {
        listeners.forEach(l -> l.onPrediction(event));
    }

    // ── Dialogs ──────────────────────────────────────────────────────────────

    private void showError(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.setResizable(true);
        a.getDialogPane().setPrefWidth(760);
        a.getDialogPane().setPrefHeight(320);
        a.showAndWait();
    }

    private void showInfo(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }
}