# Domain Entities: resource-keyword-search

## 永続化するエンティティ

変更なし。`resources` テーブルと `Resource` エンティティのスキーマ、Flyway のマイグレーションは変えない。

## 追加する型

### `ResourceSearchKeyword`（`application` パッケージ。値オブジェクト）
- **役割**: キーワードの正規化、長さの検証、LIKE パターンの作成。副作用のない純粋な処理。
- **保持するもの**: 正規化済みのキーワード（`String`）
- **提供する振る舞い**（名前は仮。Code Generation で確定する）:
  - `of(String raw)`: 正規化して `Optional<ResourceSearchKeyword>` を返す。キーワードなしなら空。100 文字を超えたら `ValidationException`（BR-01、BR-02）。
  - `likePattern()`: 小文字にしてエスケープし、前後に `%` を付けた文字列（BR-03、BR-04）。
  - `escapeLike(String)`（静的）: `\`、`%`、`_` のエスケープ。テストが直接呼べるように公開する。
- **置き場所の理由**: `ValidationException` が `application.exception` にあり、`domain` から `application` を参照しない原則を守るため、`application` に置く。

### `ResourceSpecifications`（`domain` パッケージ。検索条件の部品）
- **役割**: 検索条件（`Specification<Resource>`）を組み立てる。
- **提供する振る舞い**（名前は仮）: `search(ResourceCategory category, boolean activeOnly, String likePattern)`。カテゴリが `null` なら、その条件は付けない（BR-06）。
- **置き場所の理由**: `Resource` エンティティと `ResourceRepository` が `domain` にあり、すでに JPA に依存している。`ResourceSearchKeyword`（`application`）には依存せず、パターンの文字列だけを受け取る。

## 既存の型の変更

| 型 | 変更 |
|----|------|
| `ResourceRepository` | `JpaSpecificationExecutor<Resource>` を追加で継承する。既存の派生クエリは変えない |
| `ResourceService` | 6 引数の `list` を追加し、5 引数の版は委譲に変える（BR-12）。`keyword` ありの経路を足す |
| `ResourceController` | `@RequestParam(required = false) String keyword` を追加し、6 引数の版を呼ぶ |

## 未確認の点

- Spring Boot 4.0.6 が採用する Spring Data JPA 4.0 の `Specification` の API（`Specification.where`、`and`、`toPredicate` の引数など）は、このステージでは確認していない。Code Generation の計画の前に確認する。
- `Specification` から LIKE を作るときの `ESCAPE` 文字の指定（`CriteriaBuilder.like(式, パターン, エスケープ文字)`）は、H2 の PostgreSQL モードで動くことを、結合テストで確認する。
