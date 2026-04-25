package com.digitrecognizer.model;

import com.digitrecognizer.exceptions.InferenceException;
import com.digitrecognizer.preprocessing.ImagePreprocessor;
import org.tensorflow.Graph;
import org.tensorflow.Result;
import org.tensorflow.Session;
import org.tensorflow.ndarray.Shape;
import org.tensorflow.proto.GraphDef;
import org.tensorflow.types.TFloat32;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Concrete TF implementation of Classifier. Loads a frozen GraphDef (variables
 * baked in as constants) and runs inference by feeding the input Placeholder
 * and fetching the terminal Identity op.
 */

class TFClassifier extends Classifier {

    private static final String INPUT_OP  = "digit_input";
    private static final String OUTPUT_OP = "Identity";

    private final Graph graph;
    private final Session session;

    TFClassifier(String modelPath, ImagePreprocessor preprocessor) throws Exception {
        super(preprocessor);
        byte[] graphBytes = Files.readAllBytes(Path.of(modelPath));
        this.graph = new Graph();
        this.graph.importGraphDef(GraphDef.parseFrom(graphBytes));
        this.session = new Session(graph);
    }

    @Override
    protected float[] runInference(float[] pixels) throws InferenceException {
        try (TFloat32 inputTensor = TFloat32.tensorOf(Shape.of(1, 28, 28, 1))) {
            for (int y = 0; y < 28; y++) {
                for (int x = 0; x < 28; x++) {
                    inputTensor.setFloat(pixels[y * 28 + x], 0, y, x, 0);
                }
            }

            try (Result outputs = session.runner()
                    .feed(INPUT_OP, inputTensor)
                    .fetch(OUTPUT_OP)
                    .run()) {
                TFloat32 scoresTensor = (TFloat32) outputs.get(0);

                float[] scores = new float[10];
                for (int i = 0; i < 10; i++) {
                    scores[i] = scoresTensor.getFloat(0, i);
                }
                return scores;
            }
        } catch (Exception e) {
            throw new InferenceException("TF inference failed: " + e.getMessage(), e);
        }
    }

    @Override
    public void close() {
        if (session != null) {
            session.close();
        }
        if (graph != null) {
            graph.close();
        }
    }
}