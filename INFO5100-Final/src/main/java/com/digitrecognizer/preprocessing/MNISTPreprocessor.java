package com.digitrecognizer.preprocessing;

import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

/**
 * Converts a canvas snapshot to a 28×28 float array matching MNIST conventions.
 *
 * This preprocessor:
 *   1. Computes the center of mass of inked pixels.
 *   2. Translates the image so that center of mass sits at the canvas center,
 *      with the empty margin effectively moved from one side to the other.
 *   3. Bilinearly downsamples the whole (shifted) canvas to 28×28, with
 *      out-of-bounds samples treated as background.
 *
 * Translation without cropping preserves the digit's aspect ratio — a thin
 * stroke like "1" stays thin instead of being stretched to fill a square
 * bounding-box crop.
 */
public class MNISTPreprocessor implements ImagePreprocessor {

    private static final int   TARGET          = 28;
    private static final float DRAWN_THRESHOLD = 0.05f; // luminance above this = ink pixel

    @Override
    public float[] preprocess(WritableImage image) {
        int srcW = (int) image.getWidth();
        int srcH = (int) image.getHeight();
        PixelReader reader = image.getPixelReader();

        // ── 1. Read full canvas; accumulate weighted centroid of inked pixels ─
        float[][] gray = new float[srcH][srcW];
        double sumWeight = 0, sumRow = 0, sumCol = 0;

        for (int row = 0; row < srcH; row++) {
            for (int col = 0; col < srcW; col++) {
                Color c = reader.getColor(col, row);
                float g = (float) (0.299 * c.getRed()
                                 + 0.587 * c.getGreen()
                                 + 0.114 * c.getBlue());
                gray[row][col] = g;
                if (g > DRAWN_THRESHOLD) {
                    sumWeight += g;
                    sumRow    += g * row;
                    sumCol    += g * col;
                }
            }
        }

        // Nothing drawn — return a blank tensor
        if (sumWeight == 0) return new float[TARGET * TARGET];

        // ── 2. Shift to move centroid to the canvas center ───────────────────
        double centroidRow = sumRow / sumWeight;
        double centroidCol = sumCol / sumWeight;
        double shiftRow    = srcH / 2.0 - centroidRow;
        double shiftCol    = srcW / 2.0 - centroidCol;

        // ── 3. Bilinear downsample the shifted canvas → 28×28 ────────────────
        double scaleRow = (double) srcH / TARGET;
        double scaleCol = (double) srcW / TARGET;

        float[] pixels = new float[TARGET * TARGET];
        for (int r = 0; r < TARGET; r++) {
            for (int c = 0; c < TARGET; c++) {
                // Output pixel centre → source coords, undoing the translation
                double sr = (r + 0.5) * scaleRow - shiftRow;
                double sc = (c + 0.5) * scaleCol - shiftCol;

                // Samples outside the source are background (black = 0)
                if (sr < 0 || sr > srcH - 1 || sc < 0 || sc > srcW - 1) {
                    pixels[r * TARGET + c] = 0f;
                    continue;
                }

                int r0 = (int) sr, r1 = Math.min(r0 + 1, srcH - 1);
                int c0 = (int) sc, c1 = Math.min(c0 + 1, srcW - 1);
                double dr = sr - r0, dc = sc - c0;

                pixels[r * TARGET + c] = (float) (
                    gray[r0][c0] * (1 - dr) * (1 - dc) +
                    gray[r0][c1] * (1 - dr) *      dc  +
                    gray[r1][c0] *      dr  * (1 - dc) +
                    gray[r1][c1] *      dr  *      dc
                );
            }
        }
        return pixels;
    }
}
