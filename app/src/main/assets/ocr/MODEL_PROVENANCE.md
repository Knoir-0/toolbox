# Bundled FOSS OCR Models Provenance

All OCR models in this directory are Apache-2.0 licensed mobile ONNX exports from the official [RapidOCR](https://github.com/RapidAI/RapidOCR) (`v3.10.0`) / [PaddleOCR](https://github.com/PaddlePaddle/PaddleOCR) (PP-OCRv5) releases.

| Asset File | Upstream Model | License | Size | Upstream URL | SHA-256 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `ppocrv5_det_mobile.onnx` | `ch_PP-OCRv5_det_mobile.onnx` | Apache-2.0 | 4.6 MB | `https://www.modelscope.cn/models/RapidAI/RapidOCR/resolve/v3.10.0/onnx/PP-OCRv5/det/ch_PP-OCRv5_det_mobile.onnx` | `4d97c44a20d30a81aad087d6a396b08f786c4635742afc391f6621f5c6ae78ae` |
| `ppocrv5_rec_latin_mobile.onnx` | `latin_PP-OCRv5_rec_mobile.onnx` | Apache-2.0 | 7.5 MB | `https://www.modelscope.cn/models/RapidAI/RapidOCR/resolve/v3.10.0/onnx/PP-OCRv5/rec/latin_PP-OCRv5_rec_mobile.onnx` | `b20bd37c168a570f583afbc8cd7925603890efbcdc000a59e22c269d160b5f5a` |

- The English/Latin character dictionary (502 characters + space token + CTC blank) is embedded directly inside `ppocrv5_rec_latin_mobile.onnx`'s ONNX `metadata_props["character"]` field.
- Runtime inference uses `com.microsoft.onnxruntime:onnxruntime-android` (MIT License, Maven Central).
