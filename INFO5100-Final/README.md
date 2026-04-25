# Handwritten Digit Recognizer — INFO5100 Final

A JavaFX desktop app where you draw a digit (0–9) on a canvas with your mouse or touchscreen, and a TensorFlow CNN classifies it in real time.

## Quick Start

### 1 — Train the model (Python)

```bash
pip install -r train/requirements.txt
python train/train_model.py
```

This trains a CNN on MNIST (~5–8 epochs, >99% val accuracy) and freezes the graph to `src/main/resources/frozen_graph.pb` (variables inlined as constants).

### 2 — Run the app (Java)

```bash
mvn javafx:run
```

Requires JDK 17+ and Maven 3.8+.

---

## Architecture

```
digit-recognizer/
├── pom.xml
├── train/
│   ├── train_model.py       Python: trains CNN, exports frozen GraphDef
│   └── requirements.txt
└── src/main/java/com/digitrecognizer/
    ├── Main.java
    ├── exceptions/           ModelLoadException, InferenceException
    ├── events/               PredictionEvent, PredictionListener  (Observer)
    ├── preprocessing/        ImagePreprocessor, MNISTPreprocessor (Strategy)
    ├── model/                Classifier (Template Method), TFClassifier,
    │                         ModelLoader (Singleton + Factory), PredictionResult
    └── ui/                   DrawingCanvas, ConfidenceChart, MainWindow
```

### Design Patterns

| Pattern | Classes | Purpose |
|---|---|---|
| Template Method | `Classifier` → `TFClassifier` | Enforces preprocess → infer → postprocess pipeline |
| Strategy | `ImagePreprocessor` / `MNISTPreprocessor` | Swappable normalization logic |
| Factory | `ModelLoader.createClassifier()` | Hides TF model construction |
| Singleton | `ModelLoader` instance | TF graph + session loaded once, shared for app lifetime |
| Observer | `PredictionListener` / `PredictionEvent` | UI subscribes to model results; model knows nothing about the UI |

### Data Flow

```
User draws on canvas
  → DrawingCanvas.snapshot()
  → MNISTPreprocessor: resize 28×28, grayscale, normalize [0,1]
  → TFClassifier: float[1][28][28][1] tensor → frozen graph Session
  → PredictionResult: float[10] softmax + argmax
  → PredictionEvent fired → ConfidenceChart + label updated
```

### CNN Architecture

```
Input (28×28×1)
  Conv2D(32, 3×3, relu) → MaxPool(2×2)
  Conv2D(64, 3×3, relu) → MaxPool(2×2)
  Flatten → Dense(128, relu) → Dropout(0.5)
  Dense(10, softmax)
```
