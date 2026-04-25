package com.digitrecognizer.model;

import com.digitrecognizer.exceptions.InferenceException;
import com.digitrecognizer.preprocessing.ImagePreprocessor;
import javafx.scene.image.WritableImage;

/**
 * Template Method pattern: enforces preprocess → infer → postprocess pipeline.
 * Subclasses only override {@link #runInference(float[])}.
 */
public abstract class Classifier implements AutoCloseable {

    protected final ImagePreprocessor preprocessor;

    protected Classifier(ImagePreprocessor preprocessor) {
        this.preprocessor = preprocessor;
    }

    /** Final template method — callers always go through this. */
    public final PredictionResult classify(WritableImage image) throws InferenceException {
        float[] pixels = preprocessor.preprocess(image);
        float[] scores = runInference(pixels);
        return buildResult(scores);
    }

    /** Subclasses implement the backend-specific inference step. */
    protected abstract float[] runInference(float[] pixels) throws InferenceException;

    @Override
    public abstract void close();

    private PredictionResult buildResult(float[] scores) {
        int best = 0;
        for (int i = 1; i < scores.length; i++) {
            if (scores[i] > scores[best]) best = i;
        }
        return new PredictionResult(best, scores);
    }
}
