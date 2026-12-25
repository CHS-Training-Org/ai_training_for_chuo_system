# Logical Components: resource-keyword-search

インフラの部品（キュー、キャッシュ、サーキットブレーカー、新しいサービス）は追加しない。変更は、既存の 2 アプリの内側に収まる。

## コードの部品

| 部品 | 層 | 役割 | 関連するパターン |
|------|----|------|-----------------|
| `ResourceSearchKeyword` | `application` | キーワードの正規化、長さの検証、LIKE パターンの作成（`escapeLike`） | DP-01、DP-02 |
| `ResourceSpecifications` | `domain` | `search(category, activeOnly, likePattern)` による検索条件の組み立て | DP-02、DP-03 |
| `ResourceRepository` | `domain` | `JpaSpecificationExecutor<Resource>` を追加で継承する。既存の派生クエリは残す | DP-04 |
| `ResourceService` | `application` | 6 引数の `list`、5 引数の版からの委譲、`keyword` ありの経路 | DP-04 |
| `ResourceController` | `presentation` | `keyword` の受け取りと、`Service` への受け渡し | DP-01 |
| `GlobalExceptionHandler` | `presentation` | 変更なし（既存の `ValidationException` を `400` に変換） | DP-01 |

## ビルドと設定

| 対象 | 変更 | 関連するパターン |
|------|------|-----------------|
| `backend/build.gradle.kts` | `testImplementation("net.jqwik:jqwik:1.10.2")` を追加する。PBT のクラスの標準出力だけをコンソールに出す設定（`addTestOutputListener`）を追加する | DP-06 |
| `backend/.gitignore` | `.jqwik-database` を追加する | DP-06 |
| `jqwik.properties` | 作らない（既定で足りる） | DP-06 |
| `.github/workflows/ci-backend.yml` | 変更なし（`./gradlew test` に PBT が含まれ、シードはログに出る） | DP-06 |

## テストの部品

| 部品 | 役割 |
|------|------|
| `ResourceSearchKeywordTest` | 具体例のテスト（空白、101 文字、`%` と `_` と `\` のエスケープ、全角スペース、大文字小文字の小文字化） |
| `ResourceSearchKeywordPropertyTest` | PBT。`escapeLike` の往復（`PBT-02`）と不変条件（`PBT-03`）、`normalize` の冪等性と不変条件。オラクルの性質は、実装の手間が小さければ入れる（助言） |
| 検索文字列のジェネレーター | `PBT-07`。`%`、`_`、`\`、半角と全角の空白、タブ、日本語、絵文字を含み、長さ 0 から 150、境界値（0、100、101、空白だけ、特殊文字だけ）を含める。特殊文字の出現確率を高める。共通のテスト用ユーティリティとして 1 か所に置く。置き場所は、既存のテストのパッケージ構成を確認して、Code Generation の計画で決める |
| `ResourceServiceTest`（追加） | 6 引数の `list` が、`keyword` ありで `Specification` の経路を使い、なしで既存の経路を使うこと（Mockito）。既存の 4 件は無修正 |
| `ResourceControllerTest`（追加） | H2 上で、名称と説明の一致、大文字小文字、`NULL` の説明、AND 条件（カテゴリ、期間、ロール）、`%` の文字検索、101 文字で 400、経路間の整合（`keyword` ありの結果が、なしの結果の部分集合）、SQL の束縛の確認 |

フロントエンドのテスト：`resources.test.ts` に、`keyword` をクエリに載せることの確認を追加する（`frontend-components.md`）。

## PBT Compliance（NFR Design）

| ルール | 状態 |
|--------|------|
| PBT-08（縮小とシード、必須） | 対応。縮小は無効にしない。ランダムのシードを毎回 CI のログに出す設計。動作は作業用プロジェクトで確認済み。実際のビルドでの確認は Code Generation |
| PBT-09（フレームワーク、必須） | 対応（前のステージで jqwik 1.10.2 を採用。依存の追加は Code Generation） |
| PBT-07（ジェネレーター、必須） | 設計を記載。実装は Code Generation |
| PBT-02、PBT-03（必須） | テストの部品として計画。実装は Code Generation |
