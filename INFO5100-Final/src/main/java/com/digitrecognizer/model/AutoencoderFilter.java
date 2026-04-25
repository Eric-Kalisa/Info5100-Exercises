package com.digitrecognizer.model;

import org.tensorflow.Graph;
import org.tensorflow.Result;
import org.tensorflow.Session;
import org.tensorflow.ndarray.Shape;
import org.tensorflow.proto.GraphDef;
import org.tensorflow.types.TFloat32;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads a frozen autoencoder GraphDef and uses reconstruction error (MSE)
 * to decide whether an input looks like a valid MNIST digit.
 *
 * The autoencoder was trained only on digits, so it reconstructs them
 * accurately. Non-digits and scribbles produce high MSE and are rejected.
 *
 * Graph contract (must match train_model.py ae_serve function):
 *   Input  op : "ae_input"   shape [1, 28, 28, 1]  float32
 *   Output op : "Identity"   shape [1, 28, 28, 1]  float32
 */
public class AutoencoderFilter implements AutoCloseable {

    /**
     * Maximum MSE that still counts as a digit.
     * Set this to the value printed by train_model.py after training
     * ("Recommended starting value: X.XXXXXX").
     */
    public static final float THRESHOLD = 0.1f;

    /** Set to true to print MSE values to stdout — useful for threshold calibration. */
    private static final boolean DEBUG_MSE = true;

    private static final String INPUT_OP  = "ae_input";
    private static final String OUTPUT_OP = "Identity";

    private final Graph   graph;
    private final Session session;

    public AutoencoderFilter(String modelPath) throws Exception {
        byte[] bytes  = Files.readAllBytes(Path.of(modelPath));
        this.graph    = new Graph();
        this.graph.importGraphDef(GraphDef.parseFrom(bytes));
        this.session  = new Session(graph);
    }

    /**
     * Returns true if the preprocessed pixel array looks like a valid digit.
     *
     * @param pixels float[784] in row-major order, values in [0, 1],
     *               produced by MNISTPreprocessor.process()
     */
    public boolean isDigit(float[] pixels) {
        try (TFloat32 input = TFloat32.tensorOf(Shape.of(1, 28, 28, 1))) {
            for (int y = 0; y < 28; y++)
                for (int x = 0; x < 28; x++)
                    input.setFloat(pixels[y * 28 + x], 0, y, x, 0);

            try (Result result = session.runner()
                    .feed(INPUT_OP, input)
                    .fetch(OUTPUT_OP)
                    .run();
                 TFloat32 recon = (TFloat32) result.get(0)) {

                float mse = 0f;
                for (int y = 0; y < 28; y++)
                    for (int x = 0; x < 28; x++) {
                        float diff = pixels[y * 28 + x] - recon.getFloat(0, y, x, 0);
                        mse += diff * diff;
                    }
                mse /= 784f;
                if (DEBUG_MSE) {
                    System.out.printf("[AutoencoderFilter] MSE=%.6f  threshold=%.6f  verdict=%s%n",
                        mse, THRESHOLD, mse <= THRESHOLD ? "DIGIT" : "REJECT");
                }
                return mse <= THRESHOLD;
            }
        }
    }

    @Override
    public void close() {
        if (session != null) session.close();
        if (graph   != null) graph.close();
    }
}
