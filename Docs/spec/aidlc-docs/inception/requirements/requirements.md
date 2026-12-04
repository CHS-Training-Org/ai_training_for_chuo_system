# Requirements

## Intent Analysis

- **User Request**: `resource-list-filter.md`（リソース一覧の検索・フィルタ追加）を AI-DLC で、`dev-workflow.md` の標準開発フローに沿って実装する
- **Request Type**: Enhancement
- **Scope Estimate**: Multiple Components（backend と frontend）
- **Complexity Estimate**: Simple から Moderate
- **Depth**: Standard
- **Source**: `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`（要件 RES-01〜04、受入条件）

## Functional Requirements

| ID | 要件 | 根拠 |
|---|---|---|
| FR-01 | `GET /api/resources` に任意のクエリパラメータ `keyword`（文字列）を追加する | RES-01 |
| FR-02 | `keyword` は `resources.name` または `resources.description` に部分一致した結果だけを返す。`description` が null のリソースは、`name` が一致すれば対象になる | RES-01 |
| FR-03 | 照合は大文字・小文字を区別しない | RES-02 |
| FR-04 | `keyword` の前後の空白を除去する。除去後が空文字なら、未指定と同じ扱い（条件なし）にする | 受入条件（空で解除）、決定 Q2 |
| FR-05 | `%` `_` と、エスケープ文字そのものは、文字として照合する（ワイルドカードにしない） | 受入条件（キーワードを含む結果のみ）、決定 Q1 |
| FR-06 | `keyword` は、`category`、`from`/`to`、ロール（ADMIN だけが `is_active = false` を見られる）と AND で組み合わせる | RES-04 |
| FR-07 | `keyword` は、`from`/`to` なしの経路と、`from`/`to` ありの経路（全候補を取得して Java で占有を除外し、手動でページ分割する経路）の両方で有効にする。`totalElements` などのページ情報は、絞り込み後の件数を表す | RES-04、Reverse Engineering の所見 |
| FR-08 | `keyword` 未指定時の挙動は、現状から変えない（全件取得） | 受入条件 |
| FR-09 | `ResourceFilterForm` にキーワード入力欄を追加する。「絞り込む」の送信時、前後の空白を除いた値が空でなければ `keyword` を URL に付ける。空なら付けない | RES-03、受入条件 |
| FR-10 | 入力欄は、URL の `keyword` を初期値として表示する。「リセット」で `keyword` も解除する | RES-03 |
| FR-11 | `page.tsx` と `listResourcesAction` は `keyword` を受け取り、バックエンドへ中継する。ページ送りでも `keyword` を保持する（`PaginationNav` が `query` を引き継ぐことを確認する） | RES-03 |

## Non-Functional Requirements

- **互換性**：既存のクエリパラメータ（`category`、`from`、`to`、`page`、`size`）の挙動と、レスポンスの形（`ResourceResponse` の 9 フィールド）を変えない
- **DB**：スキーマ変更とマイグレーションは行わない。インデックスも追加しない（部分一致はインデックスを使えない。想定する件数ではテーブル全体の走査で足りると仮定する）
- **安全性**：`keyword` は SQL にパラメータとして渡し、文字列連結しない
- **保守性**：4 レイヤー（domain / application / presentation / infrastructure）の構成と、既存の命名・Javadoc の書き方に従う。条件の組み立てはロール・カテゴリ・キーワードの組み合わせでメソッドが増えない形にする（実装方式は Specification を採用、Workflow Planning で再確認）
- **テスト**：既存のバックエンドテスト（`ResourceServiceTest`、`ResourceControllerTest` ほか）を通す。追加した検索ロジックのユニットテストをバックエンドに追加する
- **品質ゲート**：`./gradlew test` と `checkstyleMain`、`pnpm test` と `pnpm lint` を通す。フォーマット（Spotless、oxfmt）を適用する

## 拡張機能

セキュリティ、レジリエンス、プロパティベーステストの各拡張は、いずれも適用しない（`Docs/spec/aidlc-state.md` に記録）。

## テストで確認する振る舞い（受入条件に対応）

1. `keyword` が名称に一致するリソースだけが返る
2. `keyword` が説明に一致するリソースだけが返る
3. 大文字・小文字の違いを無視して一致する
4. `keyword` が空文字、または空白だけのとき、全件が返る
5. `keyword` に `%` や `_` を含むとき、文字として照合される
6. `category`、`from`/`to`、ロールと組み合わせたとき、AND で絞り込まれる
7. `keyword` 未指定のとき、挙動が変わらない

## 更新が必要な仕様書（Spec-first）

- `docs-next/docs/spec/api-spec.md`：`GET /api/resources` に `keyword` の行と挙動（FR-02〜FR-07）を追記する
- `docs-next/docs/spec/screen-spec.md`：`/resources` の UI 要素にキーワード入力欄を追記する
- `requirements.md`（要件定義）の UC-02 に記述の変更が要るかは、`/update-spec` で確認する

## 範囲外

- ソート順の選択（別課題）
- 期間指定の経路が全件取得である点の改善（既存の技術的負債）
- 部分一致以外の検索（あいまい検索、全文検索、複数語の AND）
- キーワードの長さの上限

## 前提と未確認事項

- 一覧の件数は、テーブル全体を走査しても支障がない規模とみなした。実測はしていない
- フロントエンドの自動テストは、受入条件に含まれない。追加するかは Workflow Planning で決める
