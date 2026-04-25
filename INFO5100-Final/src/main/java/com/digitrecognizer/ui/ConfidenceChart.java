package com.digitrecognizer.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Displays softmax confidence scores as a labeled progress-bar chart.
 * One row per digit 0–9; the winning digit is highlighted green.
 */
public class ConfidenceChart extends VBox {

    private static final String BAR_DEFAULT  = "-fx-accent: #3498db;";
    private static final String BAR_WINNER   = "-fx-accent: #2ecc71;";

    private final ProgressBar[] bars         = new ProgressBar[10];
    private final Label[]       pctLabels    = new Label[10];

    public ConfidenceChart() {
        setSpacing(5);
        setPadding(new Insets(8));

        for (int i = 0; i < 10; i++) {
            Label digitLabel = new Label(i + ":");
            digitLabel.setMinWidth(22);
            digitLabel.setStyle("-fx-font-weight: bold;");

            bars[i] = new ProgressBar(0.0);
            bars[i].setPrefWidth(180);
            bars[i].setPrefHeight(18);
            bars[i].setStyle(BAR_DEFAULT);

            pctLabels[i] = new Label("0.0%");
            pctLabels[i].setMinWidth(48);
            pctLabels[i].setStyle("-fx-font-size: 11px;");

            HBox row = new HBox(6, digitLabel, bars[i], pctLabels[i]);
            row.setAlignment(Pos.CENTER_LEFT);
            getChildren().add(row);
        }
    }

    public void update(float[] scores, int predictedDigit) {
        for (int i = 0; i < 10; i++) {
            bars[i].setProgress(scores[i]);
            pctLabels[i].setText(String.format("%.1f%%", scores[i] * 100));
            bars[i].setStyle(i == predictedDigit ? BAR_WINNER : BAR_DEFAULT);
        }
    }

    public void reset() {
        for (int i = 0; i < 10; i++) {
            bars[i].setProgress(0.0);
            pctLabels[i].setText("0.0%");
            bars[i].setStyle(BAR_DEFAULT);
        }
    }
}
