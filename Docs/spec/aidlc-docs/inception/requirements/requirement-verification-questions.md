# Requirement Verification Questions

BookFlow では質問を `AskUserQuestion` で行うため、質問と回答をここに記録する。

## 機能要件

### Q1. 既存の空き状況リストの扱い（RSV-05）
- **回答**: カレンダーの下に残す（共存）

### Q2. カレンダーの実装方法
- **回答**: shadcn/ui と Tailwind で自作する（外部ライブラリは導入しない）

### Q3. 表示期間の変更の仕組み（RSV-04）
- **回答**: URL のクエリで持つ（Server Component がサーバーで再取得する）

### Q4. 月表示で日付セルをクリックしたときの動作（RSV-03）
- **回答**: その日の週表示に切り替える

### Q5. 週表示の空き枠の粒度と、フォームへ渡す値（RSV-03）
- **回答**: 1 時間単位。開始と終了を渡す（終了は開始の 1 時間後）。表示する時間帯は 0:00 から 24:00

## 拡張機能の採否

| 拡張機能 | 回答 |
|---|---|
| Security Baseline | 適用しない |
| Resiliency Baseline | 適用しない |
| Property-Based Testing | 適用しない |
