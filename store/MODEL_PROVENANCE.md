# Bundled ML Models & Native Dependencies Provenance

This document records the exact upstream URLs, licenses, sizes, and SHA-256 checksums for all pre-trained ML models bundled in `app/src/main/assets/`, along with the license and 16 KB ELF alignment audit of native/ML Gradle dependencies.

## 1. Bundled ML Models

| Asset Path | Upstream Model / Variant | License | Size | Upstream URL | SHA-256 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `whisper/ggml-base-q5_1.bin` | Whisper Base (`Q5_1` GGML) | MIT | 57 MB | `https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base-q5_1.bin` | `422f1ae452ade6f30a004d7e5c6a43195e4433bc370bf23fac9cc591f01a8898` |
| `models/yolox_tiny.onnx` | Megvii YOLOX-Tiny (`v0.1.1rc0`, COCO 80-class) | Apache-2.0 | 19.3 MB | `https://github.com/Megvii-BaseDetection/YOLOX/releases/download/0.1.1rc0/yolox_tiny.onnx` | `427cc366d34e27ff7a03e2899b5e3671425c262ea2291f88bb942bc1cc70b0f7` |
| `models/mobilenetv4_conv_medium_quantized.onnx` | MobileNetV4-Conv-Medium (`e500_r256_in1k`, ImageNet-1K, quantized) | Apache-2.0 | 9.5 MB | `https://huggingface.co/onnx-community/mobilenetv4_conv_medium.e500_r256_in1k/resolve/main/onnx/model_quantized.onnx` | `752e3f0cfec4cf691aa2992c7bffcd5814d0e36b36d39bf68b1227187391da6c` |
| `models/imagenet_labels.txt` | ImageNet-1K 1,000-class label list (`config.json` `id2label`) | Apache-2.0 | 21 KB | `https://huggingface.co/onnx-community/mobilenetv4_conv_medium.e500_r256_in1k/resolve/main/config.json` | `4eb3da435cf544e4a6f390f62c84cb9c9bb68cf8b14e97f8a063452382e5efd2` |
| `ocr/ppocrv5_det_mobile.onnx` | RapidOCR / PaddleOCR `ch_PP-OCRv5_det_mobile.onnx` (`v3.10.0`) | Apache-2.0 | 4.6 MB | `https://www.modelscope.cn/models/RapidAI/RapidOCR/resolve/v3.10.0/onnx/PP-OCRv5/det/ch_PP-OCRv5_det_mobile.onnx` | `4d97c44a20d30a81aad087d6a396b08f786c4635742afc391f6621f5c6ae78ae` |
| `ocr/ppocrv5_rec_latin_mobile.onnx` | RapidOCR / PaddleOCR `latin_PP-OCRv5_rec_mobile.onnx` (`v3.10.0`) | Apache-2.0 | 7.5 MB | `https://www.modelscope.cn/models/RapidAI/RapidOCR/resolve/v3.10.0/onnx/PP-OCRv5/rec/latin_PP-OCRv5_rec_mobile.onnx` | `b20bd37c168a570f583afbc8cd7925603890efbcdc000a59e22c269d160b5f5a` |

Total bundled model assets: **~98 MB** uncompressed (down from ~104 MB, plus 15 MB saved by dropping `libmediapipe_tasks_jni.so`).

## 2. Native & ML Gradle Dependencies Audit

| Coordinate | License | GPL v3.0 Compatible | 16 KB `arm64-v8a` ELF Alignment | Transitive / Telemetry Notes |
| :--- | :--- | :--- | :--- | :--- |
| `com.moizhassan.ffmpeg:ffmpeg-kit-16kb:6.1.1` | GPL-3.0 (`res/raw/license.txt`) | Yes | All 9 `.so` libs `0x4000` (OK) | Only `com.arthenica:smart-exception-*` |
| `dev.ffmpegkit-maintained:whisper-android:1.0.0` | MIT | Yes | `libwhisper.so` `0x4000` (OK) | Only Kotlin stdlib & coroutines |
| `com.microsoft.onnxruntime:onnxruntime-android:1.32.0` | MIT | Yes | `libonnxruntime.so` & `libonnxruntime4j_jni.so` `0x4000` (OK) | Zero transitive dependencies; powers OCR, YOLOX-Tiny, and MobileNetV4 |

All 14 `arm64-v8a` `.so` files in `:app:mergeReleaseNativeLibs` (including `libandroidx.graphics.path.so` and `libc++_shared.so`) have `PT_LOAD` segment alignment `>= 0x4000` (16 KB). Zero `com.google.android.gms`, `com.google.mlkit`, `com.google.mediapipe`, `com.google.android.datatransport`, or `com.google.firebase` dependencies remain in `releaseRuntimeClasspath`.
