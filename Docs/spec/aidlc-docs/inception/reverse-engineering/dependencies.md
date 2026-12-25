# Dependencies

## Internal Dependencies
```mermaid
flowchart LR
    FE[frontend] -->|HTTP| BE[backend]
```
Text: frontend は実行時に backend の REST API に依存する。コンパイル時の依存はない。型は `frontend/src/lib/types/api.ts` に手書き。

## External Dependencies
- 主要なものは technology-stack.md を参照。版の定義は `backend/build.gradle.kts` と `frontend/package.json`
- ライセンスは未調査。本課題で依存の追加は想定しない
