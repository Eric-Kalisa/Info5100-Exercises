package com.digitrecognizer.events;

import com.digitrecognizer.model.PredictionResult;

public class PredictionEvent {

    private final PredictionResult result;
    private final long timestamp;

    public PredictionEvent(PredictionResult result) {
        this.result = result;
        this.timestamp = System.currentTimeMillis();
    }

    public PredictionResult getResult() {
        return result;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
