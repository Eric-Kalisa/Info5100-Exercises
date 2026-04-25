package com.digitrecognizer.preprocessing;

import javafx.scene.image.WritableImage;


public interface ImagePreprocessor {
    /**
     * Convert a JavaFX image snapshot into a flat float array
     * suitable for the CNN input tensor.
     */
    float[] preprocess(WritableImage image);
}
