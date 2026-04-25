
package com.digitrecognizer.model;

import com.digitrecognizer.exceptions.ModelLoadException;
import com.digitrecognizer.preprocessing.MNISTPreprocessor;

import java.io.File;

/**
 * Singleton + Factory: one shared TF model loaded at most once per JVM session.
 */
public class ModelLoader {

    private static ModelLoader instance;
    private Classifier       classifier;
    private AutoencoderFilter autoencoderFilter;

    private ModelLoader() {}

    public static synchronized ModelLoader getInstance() {
        if (instance == null) {
            instance = new ModelLoader();
        }
        return instance;
    }

    /**
     * Returns the cached Classifier, loading it from disk on first call.
     * Throws ModelLoadException with actionable message if the model is missing.
     */
    public synchronized Classifier createClassifier(String modelPath) throws ModelLoadException {
        if (classifier != null) {
            return classifier;
        }

        File modelFile = new File(modelPath);
        if (!modelFile.exists() || !modelFile.isFile()) {
            throw new ModelLoadException(
                "Frozen graph not found at: " + modelFile.getAbsolutePath() +
                "\n\nFix: run  python train/train_model.py  first, then re-launch.");
        }

        try {
            classifier = new TFClassifier(modelFile.getAbsolutePath(), new MNISTPreprocessor());
            return classifier;
        } catch (Exception e) {
            throw new ModelLoadException("Failed to load TensorFlow model: " + e.getMessage(), e);
        }
    }

    public synchronized AutoencoderFilter getAutoencoderFilter(String aePath) throws ModelLoadException {
        if (autoencoderFilter != null) return autoencoderFilter;

        File aeFile = new File(aePath);
        if (!aeFile.exists() || !aeFile.isFile()) {
            throw new ModelLoadException(
                "Autoencoder not found at: " + aeFile.getAbsolutePath() +
                "\n\nFix: run  python train/train_model.py  first, then re-launch.");
        }
        try {
            autoencoderFilter = new AutoencoderFilter(aeFile.getAbsolutePath());
            return autoencoderFilter;
        } catch (Exception e) {
            throw new ModelLoadException("Failed to load autoencoder: " + e.getMessage(), e);
        }
    }

    public synchronized void closeClassifier() {
        if (classifier != null) {
            classifier.close();
            classifier = null;
        }
        if (autoencoderFilter != null) {
            autoencoderFilter.close();
            autoencoderFilter = null;
        }
    }
}
