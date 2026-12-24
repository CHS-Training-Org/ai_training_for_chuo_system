# Dependencies

## Internal Dependencies

```mermaid
flowchart LR
    frontend["frontend"] -->|REST| backend["backend"]
```

テキスト代替：frontend は実行時に backend の REST API に依存する。型は `frontend/src/lib/types/api.ts` に手書きで定義している。

## External Dependencies

主要なものは `technology-stack.md` を参照。今回の変更で新しい依存は不要の見込み。ライセンスは未調査。
