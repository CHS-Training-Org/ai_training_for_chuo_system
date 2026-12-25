# NFR Design Plan: resource-keyword-search

## 計画

- [x] Step 1: NFR Requirements（`nfr-requirements.md`、`tech-stack-decisions.md`）を読み、設計で扱う点を洗い出す
- [x] Step 2: カテゴリごとに、適用の要否を判断する（Resilience、Scalability、Performance、Security、Logical Components）
- [x] Step 3: 確認質問：PBT のシード方針（ユーザーが「ランダムのシードを毎回ログに出す」を選択）
- [x] Step 4: シードを CI のログに出す方法を、作業用プロジェクトで検証する
- [x] Step 5: 成果物を作る（`nfr-design-patterns.md`、`logical-components.md`）
- [ ] Step 6: ユーザーの承認を得る

## カテゴリごとの判断

| カテゴリ | 判断 | 根拠 |
|----------|------|------|
| Resilience Patterns | 該当なし | Resiliency Baseline は適用しない。検索条件の追加で、新しい外部依存や障害点がない |
| Scalability Patterns | 該当なし | 要求がない。件数の増加への対策（索引）は範囲外（NFR-02） |
| Performance Patterns | 何もしない（記録のみ） | 数値目標がなく、仮定した件数の範囲では全件走査で足りる |
| Security Patterns | 適用 | NFR-03 から NFR-06 |
| Logical Components | 適用（インフラ部品は追加しない） | キュー、キャッシュ、サーキットブレーカーは不要 |
