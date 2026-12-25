# 実装サマリー: resource-list-filter

## 変更
- 仕様: requirements.md（UC-02 に RES-09 を追加）、api-spec.md（`keyword`）、screen-spec.md（キーワード入力欄、0 件時の表示）
- backend: ResourceController / ResourceService / ResourceRepository。派生クエリ 8 個を Specification に置き換え
- frontend: ResourceFilterForm / resources/page.tsx / server/actions/resources.ts

## 追加
- `domain/ResourceSpecifications.java`
- `domain/ResourceSpecificationsTest.java`（3 件）
- ResourceControllerTest の検索テスト（10 件）、ResourceServiceTest の 1 件、resources.test.ts の 1 件
- Build and Test で追加: `frontend/tests/unit/components/resource-filter-form.test.tsx`（3 件。当初の計画にはない）

## 既存テストの変更
ResourceServiceTest はモック設定と `list` の引数だけを変更した。期待する結果は変えていない。

## 要件との対応
RES-01〜07 を実装。RES-03 の画面操作は Build and Test で確認する。
- PR レビュー（観点2）への対応で追加: `frontend/tests/unit/components/resources-page.test.tsx`（6 件）
