# Functional Design Plan: resource-list-keyword-search

ユニット: `resource-list-keyword-search`（縦切り 1 ユニット、BE + FE）。入力: `requirements.md`、Reverse Engineering 成果物、承認時の制約 2 点。

## 計画

- [x] Step 1: ユニットの文脈を確認する（Units Generation はスキップのため、`requirements.md` と実行計画書を入力とする）
- [x] Step 2: 本計画を作る
- [x] Step 3: 質問を作る（下記 Q1、Q2）
- [x] Step 4: 回答を確認し、曖昧さがあれば追加質問する（曖昧さなし）
- [x] Step 5: `business-logic-model.md`（検索の処理の流れ、経路の分岐）を作る
- [x] Step 6: `business-rules.md`（正規化、エスケープ、AND 条件、NULL の扱い）を作る
- [x] Step 7: `domain-entities.md`（`Resource` の使う列、`Specification` の部品、新しい型の有無）を作る
- [x] Step 8: `frontend-components.md`（フォーム、`page.tsx`、Server Action の props と流れ）を作る
- [ ] Step 9: 完了メッセージを提示し、承認を待つ

## 設計案（既存の慣習から決められるもの）

質問にせず、次の案で進める。承認ゲートで異論があれば修正する。

| # | 項目 | 案 | 根拠 |
|---|------|----|------|
| D1 | `Specification` の置き場所 | `domain` パッケージに `ResourceSpecifications`（静的ファクトリ）を置く。`ResourceRepository` は `JpaSpecificationExecutor<Resource>` も継承する | `domain` の `ResourceRepository` はすでに Spring Data と JPA に依存している。`infrastructure` に置くと、`application` から `infrastructure` への依存が増え、4 レイヤーの向きを崩す |
| D2 | 経路の分岐 | `keyword` なし（正規化後に未指定を含む）は既存の派生クエリ 6 本の経路。`keyword` ありは `findAll(Specification, Pageable)`（通常）または `findAll(Specification)`（`from`/`to` 指定時の全候補取得）。後者は取得後に既存の占有除外とページネーションを通す | 要件 NFR-02（既存の派生クエリと既存テストの期待結果を変えない）と、テスト要件の「経路の分岐」 |
| D3 | 正規化の置き場所 | `ResourceService` の静的メソッド `normalizeKeyword(String)`（戻り値は除去後の文字列。空なら `null`）。`String.strip()` を使う。`overlaps` と同じく静的メソッドとして単体テストする | `ResourceServiceTest` では `Specification` の中身を検査できない。静的メソッドなら入力と出力で検証できる。経路の分岐は Mockito の `verify` で確認する |
| D4 | エスケープの置き場所（改訂: 小文字化は両辺とも DB の `LOWER` で行う） | `ResourceSpecifications` の内側（`LIKE` を組み立てる箇所）。エスケープ文字は `\`。検索語をエスケープして前後に `%` を付け、`LOWER(列)` と `LOWER(パターン)` を比較する | ワイルドカードの扱いは `LIKE` の都合であり、`Specification` が知るべきことである。Java 側で小文字化すると、特殊な文字（トルコ語の İ など）で DB の `LOWER` と結果が食い違い得るため、両辺を DB で小文字化して揃える。実 DB の挙動は `ResourceControllerTest` で確認する |
| D5 | `description` の NULL | `name` OR `description` の OR 条件を作る。`description` が NULL なら `LIKE` は不明になるが、`name` が一致すれば OR 全体は真になる。`COALESCE` は使わない | SQL の三値論理。`name` は `NOT NULL` |
| D6 | `ResourceController` | `@RequestParam(required = false) String keyword` を足し、そのまま Service に渡す（検証・正規化はしない） | Controller を薄く保つ（既存の方針）。長さの検証もしない（FR-08） |
| D7 | 結合テストの構成 | `ResourceControllerTest` の中に `@Nested` クラスを足し、キーワード用のデータを入れる `@BeforeEach` と、削除する `@AfterEach` を持たせる。データの名前・説明は「新会議室」に一致しない文字列（例: 英字と数字を組み合わせた固有の語）にする。件数は厳密に比較せず、入れたリソースの有無で確認する | 承認時の制約 1。既存の `@BeforeEach` / `@AfterEach` と既存テストを変更せずに済む |
| D8 | FE の変更 | `ResourceFilterForm` に `defaultKeyword` と入力欄（`name="keyword"`、`type="text"`、`maxLength` なし）を足す。送信時に `trim()` し、空でなければ `keyword` を付ける。`page.tsx` は `SearchParams` に `keyword` を足し、フォームと Server Action に渡す。`listResourcesAction` は `keyword` が真のときだけクエリに載せる | FR-03、FR-05、FR-08、NFR-07（FE の除去は補助）。`PaginationNav` は変更不要（FR-10） |

## 質問

回答は `AskUserQuestion` で受け取り、下の `[Answer]:` に転記する。

## Question 1: `ResourceService.list` のシグネチャ
`keyword` を渡すために `list` の引数が増える。現在の呼び出しは、`ResourceController` に 1 か所、`ResourceServiceTest` に 4 か所ある。

A) 引数に `keyword` を足し、`ResourceServiceTest` の既存の 4 か所の呼び出しに `null` を足す（期待結果は変えない）

B) 旧シグネチャのオーバーロードを残し、新シグネチャに委譲する（既存テストは無修正。本番コードには、テストだけが呼ぶ入口が残る）

X) Other

[Answer]: A（引数に `keyword` を足し、`ResourceServiceTest` の既存 4 か所に `null` を足す。期待結果は変えない）
## Question 2: リセット後の入力欄の表示
`ResourceFilterForm` の入力欄は、制御されていない入力（`defaultValue` を使う形）である。「リセット」で URL は `/resources` に戻るが、入力欄に打った文字が表示に残る可能性がある（`defaultValue` が変わっても、すでに表示中の入力欄は更新されないため）。既存のカテゴリ・期間でも同じ構造で、キーワード欄を足すと目につきやすくなる。

A) `<form>` に、URL の値から作った `key` を付け、URL が変わるたびに入力欄を作り直す（キーワードだけでなく、既存の 3 欄の表示も URL と一致する。既存の欄の挙動が変わる）

B) 対応しない（既存の挙動のまま。実装後の手動確認で再現したら、別課題として記録する）

X) Other

[Answer]: B（対応しない）。理由: STEP-03（PR #222）で同じ構成のフォームにキーワード欄を追加したとき、「リセット」でキーワード欄が消えることを手動確認済み。今回も実装後の手動確認で再確認し、再現した場合のみ別課題として記録する

---
回答日時: 2026-12-24T10:00:50+00:00（`AskUserQuestion` で回答）
