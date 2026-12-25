# Domain Entities: resource-list-keyword-search

## 既存エンティティの利用（変更なし）

### `Resource`（`resources` テーブル）

| 属性 | 型 | 制約 | この機能での用途 |
|---|---|---|---|
| `name` | String | NOT NULL、最大 100 文字 | 検索対象 |
| `description` | String | NULL 可（TEXT） | 検索対象（NULL は OR 条件の三値論理で扱う。business-rules.md の BR-02） |
| `category` | `ResourceCategory` | CHECK 制約 | 絞り込み（既存） |
| `isActive` | boolean | NOT NULL | 可視範囲の絞り込み（既存） |

テーブル・列・インデックス・Flyway マイグレーションの追加はない（NFR-04）。

## 追加する型

### `ResourceSpecifications`（`domain` パッケージ、状態を持たない静的ファクトリ）

| メソッド | 引数 | 戻り値 | 責務 |
|---|---|---|---|
| `search` | `ResourceCategory category`（null 可）、`String keyword`（正規化済み、非 null）、`boolean activeOnly` | `Specification<Resource>` | カテゴリ（非 null のとき）、`is_active = true`（`activeOnly` のとき）、`keyword` の部分一致（`name` OR `description`、BR-02〜05）を AND で組み立てる |

- `keyword` に null を渡す呼び出しは設計上ない（null のときは Service が `Specification` 経路を選ばない）
- エスケープ（BR-04）と `LOWER`（BR-03）は、この型の内側に閉じる

## 既存インターフェースの変更

### `ResourceRepository`

- `JpaSpecificationExecutor<Resource>` を継承に加える。`findAll(Specification<Resource>)` と `findAll(Specification<Resource>, Pageable)` が使えるようになる
- 既存の派生クエリ 6 本と `findByIdForUpdate` は変更しない（NFR-02）

### `ResourceService`

- `list` の引数に `String keyword` を足す（引数の位置は `category` の次）。呼び出し元は `ResourceController` 1 か所と `ResourceServiceTest` の 4 か所（確認質問 Q1 への回答 A）
- `public static String normalizeKeyword(String)` を足す（`overlaps` と同じ静的メソッドの流儀。BR-01）
- `listPaginated`、`listWithAvailabilityFilter`、`fetchAllCandidates` の引数に正規化後の `keyword` を足す

### `ResourceController`

- `list` に `@RequestParam(required = false) String keyword` を足す

## 依存の向き

```
presentation (ResourceController)
    -> application (ResourceService)
        -> domain (ResourceRepository, ResourceSpecifications, Resource)
```

`ResourceSpecifications` は `domain` に置く。`domain` の `ResourceRepository` が Spring Data と JPA に依存している既存の構造に揃える。`application` から `infrastructure` への新しい依存は作らない（NFR-03）。

## 実装時に確認する点

- Spring Boot 4.0 系の Spring Data JPA における `Specification` の API の形（合成メソッド、`null` の扱い）は、コンパイルして確認する。設計は `Specification` が AND / OR で合成できることだけを前提にする
- `Resource` のフィールド名（`isActive`）と JPA の属性パス名が一致するか、コンパイルとテストで確認する
