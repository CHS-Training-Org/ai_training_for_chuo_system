# Domain Entities: resource-keyword-search

## 既存エンティティ（変更なし）

### Resource
| フィールド | 型 | 制約 | 検索との関係 |
|---|---|---|---|
| `id` | UUID | 必須 | - |
| `name` | 文字列 | 必須、100 文字以内 | 検索対象（部分一致） |
| `category` | ResourceCategory | 必須（`ROOM` / `EQUIPMENT` / `VEHICLE`） | 絞り込み条件（AND） |
| `capacity` | 整数 | 任意 | - |
| `location` | 文字列 | 任意、200 文字以内 | 検索対象外 |
| `requiresApproval` | 真偽 | 必須 | - |
| `isActive` | 真偽 | 必須 | 非 ADMIN の絞り込み条件 |
| `description` | テキスト | 任意（null 可） | 検索対象（部分一致） |
| `createdAt` | 日時 | 必須 | - |

- **データモデルの変更**: なし。テーブル、カラム、マイグレーションは変えない。
- **インデックス**: 追加しない。`LIKE '%…%'`（前方が不定の部分一致）は通常のインデックスを使えないが、現在のリソース数では問題にならず、全文検索は対象外（要件定義書）。

## 概念: 検索条件

新しいエンティティや DTO は作らない。検索条件は、次の要素の組み合わせとして扱う。

| 要素 | 由来 | 型 | 未指定のとき |
|---|---|---|---|
| keyword | クエリパラメータ `keyword` | 文字列 | null（フィルタしない） |
| category | クエリパラメータ `category` | ResourceCategory | null（全カテゴリ） |
| isAdmin | 認証済みユーザーのロール | 真偽 | - |
| from / to | クエリパラメータ | 日時 | null（空き確認しない） |

## 検索条件の部品（`ResourceSpecifications`、新規クラス）

`Resource` に対する、再利用可能な小さな条件を、静的ファクトリとして持つ。

| 部品 | 意味 |
|---|---|
| `keywordContains(keyword)` | 名称または説明に keyword を含む（BR-02〜BR-05） |
| `isActive()` | 有効なリソースのみ |
| `hasCategory(category)` | 指定カテゴリのみ |

- **配置**: `domain` パッケージ（`ResourceRepository` と同じ場所）。永続化の条件を表すものとして、Repository の近くに置く。
- **責務**: 条件の組み立てだけを持つ。業務判断（どの条件をいつ使うか）は `ResourceService` が持つ。

## 関係

- `ResourceService` が `ResourceSpecifications` の部品を組み合わせ、`ResourceRepository`（`JpaSpecificationExecutor` を追加で継承）に渡す。
- `ResourceResponse`（レスポンス DTO）は変更しない。
