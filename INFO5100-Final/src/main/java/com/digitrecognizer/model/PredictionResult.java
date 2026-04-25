package com.digitrecognizer.model;

public class PredictionResult {

    private final int predictedDigit;
    private final float[] confidenceScores;

    public PredictionResult(int predictedDigit, float[] confidenceScores) {
        this.predictedDigit = predictedDigit;
        this.confidenceScores = confidenceScores.clone();
    }

    public int getPredictedDigit() {
        return predictedDigit;
    }

    /** Returns a defensive copy of all 10 softmax scores. */
    public float[] getConfidenceScores() {
        return confidenceScores.clone();
    }

    public float getConfidence(int digit) {
        return confidenceScores[digit];
    }

    public float getTopConfidence() {
        return confidenceScores[predictedDigit];
    }
}
