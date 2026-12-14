# Third-party notices

Bamboo bundles the following third-party work.

## CC-CEDICT

The dictionary data in `app/src/main/assets/dictionary/cedict.txt.gz.bin` is a CC-CEDICT export.

- Copyright CC-CEDICT contributors.
- License: Creative Commons Attribution-ShareAlike 4.0 International (CC BY-SA 4.0).
- Source: https://www.mdbg.net/chinese/dictionary?page=cc-cedict
- License text: https://creativecommons.org/licenses/by-sa/4.0/

The app stores the dictionary in a local SQLite FTS4 index and displays definitions with attribution. The bundled asset notice is at `app/src/main/assets/licenses/CC-CEDICT.txt`.

## Unicode Kangxi radicals and Unihan

The radical reference uses Kangxi radical order and simplified component forms. Its Mandarin readings and concise English meanings are derived from Unicode Unihan data version 18.0.0.

- Copyright © 1991-2026 Unicode, Inc.
- License: Unicode License V3, https://www.unicode.org/license.txt
- Source: https://www.unicode.org/Public/UCD/latest/ucd/Unihan.zip

The table itself is at `app/src/main/kotlin/com/bamboo/app/radicals/KangxiRadicals.kt`. The bundled notices are at `app/src/main/assets/licenses/KANGXI-RADICALS.txt` and `app/src/main/assets/licenses/UNICODE.txt`.

## PP-OCRv5 models

`app/src/main/assets/ocr/det.onnx`, `app/src/main/assets/ocr/rec.onnx`, and `app/src/main/assets/ocr/charset.txt` are the PP-OCRv5 mobile detection and recognition models and character table.

- Copyright PaddlePaddle Authors.
- Part of PaddleOCR: https://github.com/PaddlePaddle/PaddleOCR
- License: Apache License 2.0, https://www.apache.org/licenses/LICENSE-2.0
- ONNX exports obtained from https://huggingface.co/bukuroo/PPOCRv5-ONNX

The bundled asset notice is at `app/src/main/assets/licenses/PP-OCRv5.txt`.

## Kuromoji and IPADIC

- Kuromoji 0.9.0, Copyright Atilika Inc. and contributors. Apache License 2.0. https://www.atilika.org/
- IPADIC dictionary, Copyright Nara Institute of Science and Technology (NAIST). Distributed under the IPADIC license. The dictionary resources are packaged inside the Kuromoji IPADIC artifact.

Bamboo uses Kuromoji for Japanese tokenization, Japanese readings, and as part of the segmentation pipeline.

## ONNX Runtime

- Copyright Microsoft Corporation.
- MIT License. https://github.com/microsoft/onnxruntime

## AndroidX, Jetpack Compose, Material Icons

- Copyright The Android Open Source Project.
- Apache License 2.0. https://www.apache.org/licenses/LICENSE-2.0

Custom bamboo leafline artwork and the local icon set are drawn for Bamboo. Material icon path conventions are used for a small number of utility icons.
