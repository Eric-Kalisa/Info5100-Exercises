package com.digitrecognizer.events;

@FunctionalInterface
public interface PredictionListener {
    void onPrediction(PredictionEvent event);
}
