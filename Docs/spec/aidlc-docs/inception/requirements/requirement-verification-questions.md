# 要件確認質問

対象: `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`（RES-01〜04）

リクエスト分析: 明確（Enhancement、複数コンポーネント = BE + FE + 仕様書、複雑度は Simple）。要件の深さは Standard。シートに書かれていない挙動の境界と、拡張機能の適用可否だけを確認する。回答は `AskUserQuestion` で受け取り、下の `[Answer]:` に転記する。

## Question 1: キーワードの前後の空白と空文字
`keyword` の前後に空白がある場合、または空白だけの場合、どう扱うか。

A) 前後の空白を除去する。空白だけの場合は未指定として扱う（全件取得）

B) 除去せず、入力された文字列のまま部分一致する

X) Other

[Answer]: A（前後を除去し、空白のみは未指定）
## Question 2: 空白を含むキーワード
「会議室 プロジェクター」のように空白を含む入力をどう扱うか。

A) 全体を 1 つの文字列として部分一致する（シートの RES-01 の文言どおり）

B) 空白で区切り、すべての語を含む結果に絞る（AND 検索）

X) Other

[Answer]: A（全体を 1 つの文字列として部分一致）
## Question 3: ワイルドカード文字（`%` `_`）
LIKE 検索では `%` と `_` がワイルドカードになる。ユーザーが入力したこれらの文字をどう扱うか。

A) リテラルの文字として検索する（エスケープする）

B) 特別な扱いをしない（ワイルドカードとして働いてよい）

X) Other

[Answer]: A（リテラルとして検索。エスケープする）
## Question 4: キーワードの最大長
`resources.name` は最大 100 文字。`keyword` に長さの上限を設けるか。

A) 上限 100 文字とし、超えたら 400（`VALIDATION_ERROR`）を返す

B) 上限を設けない

X) Other

[Answer]: B（上限を設けない）
## Question 5: 検索ロジックの実装方式
シートの「AI 活用ポイント」にある設計判断。

A) JPA の `Specification` で動的に条件を組み立てる（既存の派生クエリ 6 本はそのまま残す）

B) `@Query` でカスタム JPQL を書く（`:keyword IS NULL OR ...` 形式の条件を 1 本に集約）

C) 既存方式（派生クエリ）にキーワード版のメソッドを足す

X) Other

[Answer]: A（JPA Specification）
## Question 6: テストの範囲
シートの受入条件は「バックエンドのユニットテスト追加」まで。フロントエンドのテストを追加するか。

A) BE のテストに加え、FE は Server Action の単体テスト（`resources.test.ts`）に `keyword` のケースを足す

B) A に加え、`/resources` の Playwright E2E を新設する

C) BE のテストのみ（シートの最小範囲）

X) Other

[Answer]: A（BE のテスト + FE は Server Action の単体テスト）
## Question 7: Security Baseline 拡張
Should security extension rules be enforced for this project?

A) Yes — enforce all SECURITY rules as blocking constraints (recommended for production-grade applications)

B) No — skip all SECURITY rules (suitable for PoCs, prototypes, and experimental projects)

X) Other

[Answer]: B（No）
## Question 8: Resiliency Baseline 拡張
Should the resiliency baseline be applied to this project? （AWS Well-Architected 信頼性の柱に基づく設計時の指針。本番可用性の保証ではない）

A) Yes — apply the resiliency baseline as directional best practices

B) No — skip the resiliency baseline (suitable for PoCs, prototypes, and experimental projects)

X) Other

[Answer]: B（No）
## Question 9: Property-Based Testing 拡張
Should property-based testing (PBT) rules be enforced for this project?

A) Yes — enforce all PBT rules as blocking constraints

B) Partial — enforce PBT rules only for pure functions and serialization round-trips

C) No — skip all PBT rules (suitable for simple CRUD applications, UI-only projects, or thin integration layers)

X) Other

[Answer]: C（No）

---
回答日時: 2026-12-24T09:26:18+00:00（`AskUserQuestion` で回答。回答どうしの矛盾・曖昧さなし）
