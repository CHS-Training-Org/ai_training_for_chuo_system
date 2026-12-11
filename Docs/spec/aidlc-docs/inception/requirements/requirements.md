# Requirements - resource-list-filter

## Intent Analysis
- **User Request**: リソース一覧にキーワード検索を追加する（課題シート `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`）
- **Request Type**: Enhancement（既存機能の拡張）
- **Scope**: 複数コンポーネント（BE の API・Service・Repository と FE のフォーム・Action）
- **Complexity**: Simple〜Moderate
- **Depth**: Minimal（要件が明確なため）

## Functional Requirements
| # | 要件 | 出典 |
|---|------|------|
| FR-01 | `GET /api/resources` に `keyword`（任意）を追加し、`resources.name` と `resources.description` への部分一致で絞り込む | RES-01 |
| FR-02 | 比較は大文字・小文字を区別しない | RES-02 |
| FR-03 | `ResourceFilterForm` にキーワード入力欄を追加し、「絞り込む」送信時に `keyword` を URL パラメータに付与する。空欄なら付与しない | RES-03 |
| FR-03a | FR-03 補足：URL の `keyword` をフォームの初期値（`defaultKeyword`）に反映し、リロード後も入力値が残る | ユーザー追記 |
| FR-04 | 既存のカテゴリ・期間（from/to）フィルタと AND で組み合わせる | RES-04 |
| FR-05 | `keyword` 未指定時の挙動は現状と同じ | 受入条件 |
| FR-06 | ADMIN は inactive を含み、それ以外は active のみ、という既存のロール別挙動を保つ | 既存仕様 |

## 確定した設計判断（確認質問の回答）
| 項目 | 決定 |
|---|---|
| 実装方式 | JPA Specification（`JpaSpecificationExecutor<Resource>`） |
| キーワードの扱い | 前後空白を trim した単一文字列の部分一致。空白のみは未指定扱い。ここでの空白には全角スペース（U+3000）も含み、全角スペースのみも未指定扱い。複数語分割はしない |
| `%` `_` `\` | リテラルとして扱う（LIKE のエスケープ） |
| 拡張機能 | Security / Resiliency / PBT すべて無効 |

## スコープ外
- `from` / `to` の片方だけを指定すると 400 でエラー画面になる既存の挙動は、本課題では修正しない

## Non-Functional Requirements
- DB マイグレーション不要。`from`/`to` の Java 側空き判定は変更しない
- `description` は null 可なので null でも例外にしない
- 4 層アーキテクチャと既存の Javadoc 規約を守る

## 受入条件
課題シートの 6 項目に従う。加えて、次をテストで確認する。
- `%` を含むキーワードがリテラル検索になること
- 半角・全角スペースのみのキーワードが未指定扱いになること
- 大文字・小文字を区別しないこと（FR-02）
- `description` が null のリソースがあってもエラーにならないこと
- キーワード検索時も、ADMIN は inactive を含み、一般ユーザーは active のみという出し分けが保たれること（FR-06）
- リロード後も URL の `keyword` がフォームの初期値に残ること（FR-03a）

## 影響する spec
- `docs-next/docs/spec/api-spec.md` §`GET /api/resources`
- `docs-next/docs/spec/screen-spec.md` §`/resources`
