"""
Train a CNN on MNIST and export as a frozen TensorFlow GraphDef.

Usage
-----
  cd <project-root>
  python train/train_model.py

Output
------
  src/main/resources/frozen_graph.pb   ← loaded by TFClassifier.java

Graph contract (must match TFClassifier.java constants)
-------------------------------------------------------
  Input  op : "digit_input"   shape [None, 28, 28, 1]  float32 (Placeholder)
  Output op : "Identity"      shape [None, 10]          float32 (softmax)

We emit a frozen GraphDef (variables baked in as constants) rather than a
SavedModel because TF Java's SavedModelBundle does not bridge Keras 2/3
object-graph checkpoint names to the graph's VarHandleOp names, producing
"Could not find variable X/kernel" at inference time.
"""

import os
import sys
import numpy as np

# Windows consoles default to CP1252 and choke on the Unicode glyphs in our
# progress prints.
sys.stdout.reconfigure(encoding="utf-8")

# Force Keras 2 (tf-keras) as the active Keras backend. Keras 3 (the default in
# TF 2.16+) saves variables under object-graph paths like
# "inner_model/_operations/1/_kernel", but the graph's VarHandleOps reference
# flat names like "conv2d_1/kernel". Python bridges the gap via a tracker; TF
# Java's SavedModelBundle does not, and inference fails with
# "Could not find variable X/kernel". Keras 2's SavedModel format uses the
# flat names throughout, which loads cleanly in TF Java.
os.environ["TF_USE_LEGACY_KERAS"] = "1"

try:
    import tensorflow as tf
except ImportError:
    sys.exit("TensorFlow not installed. Run:  pip install -r train/requirements.txt")

# ── Paths ────────────────────────────────────────────────────────────────────

SCRIPT_DIR        = os.path.dirname(os.path.abspath(__file__))
RESOURCES_DIR     = os.path.normpath(os.path.join(SCRIPT_DIR, "../src/main/resources"))
FROZEN_GRAPH_PATH = os.path.join(RESOURCES_DIR, "frozen_graph.pb")
AE_PATH           = os.path.join(RESOURCES_DIR, "autoencoder.pb")


# ── Model ────────────────────────────────────────────────────────────────────


def build_autoencoder() -> tf.keras.Model:
    """Convolutional autoencoder — captures spatial stroke structure far better
    than a dense model, producing a wider MSE gap between digits and non-digits.
    """
    inputs = tf.keras.Input(shape=(28, 28, 1), name="ae_input")
    # Encoder
    x = tf.keras.layers.Conv2D(32, 3, activation="relu", padding="same")(inputs)
    x = tf.keras.layers.MaxPooling2D(2)(x)                            # → 14×14×32
    x = tf.keras.layers.Conv2D(64, 3, activation="relu", padding="same")(x)
    x = tf.keras.layers.MaxPooling2D(2)(x)                            # → 7×7×64
    # Decoder
    x = tf.keras.layers.Conv2DTranspose(64, 3, activation="relu", padding="same")(x)
    x = tf.keras.layers.UpSampling2D(2)(x)                            # → 14×14×64
    x = tf.keras.layers.Conv2DTranspose(32, 3, activation="relu", padding="same")(x)
    x = tf.keras.layers.UpSampling2D(2)(x)                            # → 28×28×32
    decoded = tf.keras.layers.Conv2DTranspose(
        1, 3, activation="sigmoid", padding="same")(x)                # → 28×28×1
    return tf.keras.Model(inputs, decoded, name="digit_autoencoder")


def build_model() -> tf.keras.Model:
    inputs = tf.keras.Input(shape=(28, 28, 1), name="digit_input")
    x = tf.keras.layers.Conv2D(32, (3, 3), activation="relu", padding="same")(inputs)
    x = tf.keras.layers.MaxPooling2D((2, 2))(x)
    x = tf.keras.layers.Conv2D(64, (3, 3), activation="relu", padding="same")(x)
    x = tf.keras.layers.MaxPooling2D((2, 2))(x)
    x = tf.keras.layers.Flatten()(x)
    x = tf.keras.layers.Dense(128, activation="relu")(x)
    x = tf.keras.layers.Dropout(0.5)(x)
    outputs = tf.keras.layers.Dense(10, activation="softmax", name="scores")(x)
    return tf.keras.Model(inputs, outputs, name="digit_cnn")


# ── Main ─────────────────────────────────────────────────────────────────────

def main():
    print(f"TensorFlow {tf.__version__}")
    print("=" * 50)

    # 1. Load + preprocess MNIST
    print("Loading MNIST …")
    (x_train, y_train), (x_test, y_test) = tf.keras.datasets.mnist.load_data()

    x_train = x_train.astype("float32")[..., None] / 255.0   # [60000, 28, 28, 1]
    x_test  = x_test.astype("float32")[..., None]  / 255.0   # [10000, 28, 28, 1]
    y_train = tf.keras.utils.to_categorical(y_train, 10)
    y_test  = tf.keras.utils.to_categorical(y_test,  10)

    # 2. Build + compile
    print("Building CNN …")
    model = build_model()
    model.summary()

    model.compile(
        optimizer=tf.keras.optimizers.Adam(learning_rate=1e-3),
        loss="categorical_crossentropy",
        metrics=["accuracy"],
    )

    # 3. Train
    print("\nTraining …")
    model.fit(
        x_train, y_train,
        epochs=8,
        batch_size=128,
        validation_split=0.1,
        callbacks=[
            tf.keras.callbacks.EarlyStopping(
                patience=2, restore_best_weights=True, verbose=1
            )
        ],
    )

    # 4. Evaluate
    loss, acc = model.evaluate(x_test, y_test, verbose=0)
    print(f"\nTest accuracy : {acc * 100:.2f}%")

    # 5. Freeze the model: trace it into a concrete function, then inline every
    #    Variable as a constant. The result is a self-contained GraphDef that
    #    TF Java can load with Graph.importGraphDef() — no SavedModelBundle, no
    #    variable restore, no checkpoint name bridging.
    from tensorflow.python.framework.convert_to_constants import (
        convert_variables_to_constants_v2,
    )

    print(f"\nFreezing graph to {FROZEN_GRAPH_PATH}")
    os.makedirs(RESOURCES_DIR, exist_ok=True)

    @tf.function(input_signature=[
        tf.TensorSpec(shape=[None, 28, 28, 1], dtype=tf.float32, name="digit_input")
    ])
    def serve(digit_input):
        return model(digit_input, training=False)

    concrete = serve.get_concrete_function()
    frozen = convert_variables_to_constants_v2(concrete)

    with open(FROZEN_GRAPH_PATH, "wb") as f:
        f.write(frozen.graph.as_graph_def().SerializeToString())

    print("Done — CNN saved.")

    # 6. Train the autoencoder on MNIST digits only.

    print("Building autoencoder …")
    autoencoder = build_autoencoder()
    autoencoder.compile(optimizer="adam", loss="mse")

    print("Training autoencoder …")
    autoencoder.fit(
        x_train, x_train,
        epochs=10,
        batch_size=256,
        validation_split=0.1,
        callbacks=[
            tf.keras.callbacks.EarlyStopping(
                patience=2, restore_best_weights=True, verbose=1
            )
        ],
    )

    # Compute reconstruction MSE percentiles on the canvas-preprocessed test set.
    # These values are what the Java filter will see at runtime.
    recon          = autoencoder.predict(x_test, verbose=0)
    mse_per_sample = np.mean((x_test - recon) ** 2, axis=(1, 2, 3))
    p95 = float(np.percentile(mse_per_sample, 95))
    p99 = float(np.percentile(mse_per_sample, 99))
    print(f"\n>>> THRESHOLD options for AutoencoderFilter.java:")
    print(f"    95th percentile (stricter, rejects ~5%  of real digits): {p95:.6f}")
    print(f"    99th percentile (looser,   rejects ~1%  of real digits): {p99:.6f}")
    print(f"    Recommended starting value: {p99:.6f} <<<")
    threshold = p99

    @tf.function(input_signature=[
        tf.TensorSpec(shape=[None, 28, 28, 1], dtype=tf.float32, name="ae_input")
    ])
    def ae_serve(ae_input):
        return autoencoder(ae_input, training=False)

    ae_concrete = ae_serve.get_concrete_function()
    ae_frozen   = convert_variables_to_constants_v2(ae_concrete)

    with open(AE_PATH, "wb") as f:
        f.write(ae_frozen.graph.as_graph_def().SerializeToString())

    print(f"Autoencoder frozen → {AE_PATH}")
    print(f"\nRe-launch the Java app:  mvn javafx:run")

if __name__ == "__main__":
    main()
