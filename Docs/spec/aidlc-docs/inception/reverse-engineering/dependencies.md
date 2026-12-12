# Dependencies

## Internal Dependencies
frontend -> backend（REST）。backend: presentation -> application -> domain <- infrastructure

## External Dependencies
- CSV ライブラリ（opencsv 等）は `backend/build.gradle.kts` に無い。追加の要否は設計で決める
- Spring Web（`StreamingResponseBody` / `ResponseEntity` が利用可能）
