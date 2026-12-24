# Code Quality Assessment

## Test Coverage

網羅率は測定していない。テストも今回は実行していない。

- backend：Service 単体テストと Controller 結合テストがある。`from`/`to` なしの category 絞り込みと、ページ境界のテストは `ResourceServiceTest` に無い
- frontend：`listResourcesAction` のテストは、クエリパラメータが送られたことを検証していない

## Code Quality Indicators

- Lint・Format・CI（`ci-backend.yml` / `ci-frontend.yml`）が設定済み

## 今回の変更で注意する点

- `listWithAvailabilityFilter` は全件を取得してから Java で絞る（既存の設計）
- H2（テスト）と PostgreSQL（本番）で、`ILIKE` や null パラメータを含む `LOWER(...)` の挙動が異なる可能性がある。設計時に要検証
- `ResourceFilterForm` の入力欄は非制御（`defaultValue`）。「リセット」後に表示値が残る可能性がある（未確認）

## 既存テストによる制約

`ResourceServiceTest` は `list(null, null, null, false, pageable)` を 5 引数で呼び、`findByIsActiveTrue(pageable)`、`findAll(pageable)`、`findByIsActiveTrue()` を個別にスタブしている。

- `list` の引数を増やすと、テストの呼び出し側を直さない限りコンパイルできない
- キーワード未指定時の取得も `Specification` や単一の `@Query` に置き換えると、スタブが効かず失敗する

受入条件「既存テストが引き続き pass する」に関わるため、設計方式を選ぶ際の判断材料になる。

## 仕様で未定の点

- 要件 ID の衝突：課題シートの RES-01〜04 は、`requirements.md` の既存の RES-01〜08 と番号が重なり意味が異なる。仕様へ統合する際は別の番号が必要

- キーワード中の `%` `_` の扱い
- 前後の空白の扱い
- 最大文字数
