# Dependencies

## Internal Dependencies

```mermaid
flowchart LR
    FE["frontend"] -->|"REST /api"| BE["backend"]
    BE --> PG[("PostgreSQL")]
```

### frontend depends on backend
- **Type**: Runtime
- **Reason**: Server Actions が REST API を呼ぶ（本課題では統計 API を追加）

## External Dependencies
- バックエンドは既存の依存（Spring Data JPA）で集計できる見込み
- フロントエンドはグラフ描画ライブラリの追加が必要になる見込み（候補はシートの AI 活用ポイントにある `recharts`・`chart.js` 等）。選定は要件分析・設計で行う
