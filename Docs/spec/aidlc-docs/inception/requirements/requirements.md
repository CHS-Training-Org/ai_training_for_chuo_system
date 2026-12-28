# Requirements: リソース一覧の検索・フィルタ追加

入力: `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`（Issue #23）、Reverse Engineering 成果物、確認質問への回答。

## Intent Analysis

- **User Request**: リソース一覧（`/resources`、`GET /api/resources`）に、名称・説明文へのキーワード部分一致検索を追加する（STEP-04、同じ課題の 2 回目の実装）
- **Request Type**: Enhancement（UC-02 の拡張）
- **Scope Estimate**: Multiple Components（BE の Controller / Service / Repository、FE の Server Action / ページ / フィルタフォーム、仕様書）
- **Complexity Estimate**: Simple〜Moderate（要件は明確。複雑さは Repository のクエリ設計と、期間指定ありの経路との両立にある）
- **Requirements Depth**: Standard

## 確認質問と回答（`AskUserQuestion` で実施）

| # | 質問 | 回答 |
|---|------|------|
| 1 | 空白区切りの複数語の扱い | 全体を 1 つの文字列として部分一致（前後の空白は除去） |
| 2 | `%` `_` の扱い | リテラルとしてエスケープする |
| 3 | BE の実装方式 | `@Query` のカスタム JPQL。`category` と有効のみの条件は省略可能な条件（`(:category IS NULL OR r.category = :category)` の形）にし、クエリは Page 版と List 版の 2 本に抑える。既存の派生クエリ 6 本は変更しない。理由は、コーディング規約（派生クエリまたは JPQL）と `ReservationRepository` の `@Query` の先例に合わせるため |
| 4 | 要件 ID の衝突 | `requirements.md` に `RES-09` 以降で追加する |
| 5 | `keyword` の長さ上限 | 上限なし |
| 6 | Security Baseline | 適用しない |
| 7 | Resiliency Baseline | 適用しない |
| 8 | Property-Based Testing | 適用しない |

## Functional Requirements

課題シートの要件 ID と `requirements.md` に追加する ID の対応を併記する。

| 本書 ID | シート ID | 要件 | `requirements.md` への追加 ID |
|---------|-----------|------|------------------------------|
| FR-1 | RES-01 | `GET /api/resources` に任意のクエリパラメータ `keyword` を追加し、`resources.name` または `resources.description` への部分一致で結果を絞り込める | RES-09 |
| FR-2 | RES-02 | 検索は大文字・小文字を区別しない | RES-10 |
| FR-3 | RES-03 | `ResourceFilterForm` にキーワード入力欄を追加し、「絞り込む」送信時に `keyword` を URL パラメータとして付与する | RES-11 |
| FR-4 | RES-04 | 既存のカテゴリ・期間フィルタとキーワードは AND 条件で組み合わせられる | RES-12 |

### キーワードの解釈（回答 1・2・5 の反映）

- FR-5：`keyword` の前後の空白は除去する。除去後に空なら未指定として扱う（キーワード条件の解除）
- FR-6：入力全体を 1 つの文字列として部分一致する。空白で分割しない
- FR-7：`%` `_` とエスケープ文字自体は、LIKE のワイルドカードとして働かせず、文字どおりに照合する
- FR-8：長さの上限は設けない（バリデーションエラーにしない）
- FR-9：`keyword` 未指定時（空白のみを含む）の動作は既存と変わらない（既存の派生クエリ経路をそのまま使う）
- FR-10：`description` が null のリソースは、`name` が一致すれば結果に含まれる。`description` が null であることでエラーにならない
- FR-11：ロール別の可視性は変わらない（ADMIN は `is_active = false` も含む、他は有効のみ）。キーワードはこの条件に AND で加わる
- FR-12：`from`/`to` 指定時の経路（候補を全件取得し Java で占有リソースを除外して手動ページ分割）でも、候補の取得段階でキーワード条件を適用する
- FR-13：FE はキーワードを URL の `keyword` パラメータで保持し、ページ送り（`PaginationNav` の `query`）でも引き継ぐ。リセットでは URL から `keyword` が消え、キーワード条件が解除される。入力欄の表示は、既存の開始・終了日時の欄と同じ挙動（`defaultValue` による非制御入力）に合わせる。リセット時に入力欄の表示を即時に空にする制御は、この課題では追加しない

### 実装方針の制約（回答 3）

- C-1：Repository には JPQL の `@Query` を、Page 版と List 版の 2 本だけ追加する。`category` とロール別の有効条件は省略可能な条件として 1 本のクエリに収める
- C-2：既存の派生クエリ 6 本と、その呼び出し箇所のうちキーワードなしの経路は変更しない
- C-3：大文字小文字の非区別は `lower()` による比較で行う（`ILIKE` は JPQL 標準でなく、H2 テストと PostgreSQL の両方で動かすため）。エスケープは `ESCAPE` 句と Service 側のエスケープ処理で行う

## Non-Functional Requirements

- NFR-1（互換性）：`keyword` 未指定のリクエストとレスポンスの形は変えない。レスポンス DTO（`ResourceResponse`）は変更しない
- NFR-2（テスト）：BE の既存テストが引き続き pass する。検索ロジックの単体テストを `ResourceServiceTest` などに追加する。H2 上で JPQL 自体が動くことは結合テスト（`ResourceControllerTest`）で確認する
- NFR-3（性能）：`name`/`description` への専用インデックスは追加しない。前方一致でない `LIKE '%…%'` は全件走査になるが、リソース数が少ない前提で許容する。スキーマ変更（Flyway マイグレーション）は行わない
- NFR-4（規約）：BE は 4 レイヤーを守り、Spotless / Checkstyle を通す。FE は oxlint / oxfmt を通し、Server Components 優先、フォームは既存パターンに合わせる
- NFR-5（スコープ）：Security / Resiliency / Property-Based Testing の拡張は適用しない

## リスクと注意点

- R-1：省略可能な条件 `(:category IS NULL OR …)` は、PostgreSQL で null の enum パラメータの型推論に失敗することがある。H2 のテストでは検出できない。Code Generation で、DevContainer の中で起動済みの PostgreSQL に対する動作確認を計画に含めるか、型を明示する書き方（`CAST` など）を検討する。確認の前提として、`docker compose up` は実行しない（DB は起動済みのものを使う）。アプリの起動は VS Code の Run and Debug で行う。`keyword` 未指定時に新クエリを使わない（FR-9）ことで、`keyword` 自体が null になる事故は避ける
- R-2：課題シートの ID と `requirements.md` の既存 ID が衝突している。仕様書へは `RES-09`〜`RES-12` で追加し、本書の対応表を根拠とする
- R-3：`ResourceFilterForm` の既存の不備（未使用の `searchParams` 依存、無効な `replace("T", "T")`）は、この課題では触らないと決めた。キーワード欄の追加に必要な箇所だけを変更する

## 受入条件との対応

| 課題シートの受入条件 | 本書の要件 |
|----------------------|------------|
| キーワードで絞り込むと名称または説明に含む結果のみ表示 | FR-1, FR-2, FR-6, FR-10 |
| 空にして「絞り込む」でキーワード条件が解除される | FR-3, FR-5, FR-13 |
| カテゴリ・期間フィルタと同時に指定できる（AND） | FR-4, FR-11, FR-12 |
| `keyword` 未指定時は既存と変わらない | FR-9, NFR-1 |
| 既存の BE テストが pass する | NFR-2, C-2 |
| 検索ロジックのユニットテストを BE に追加する | NFR-2 |

## 更新が必要な仕様書（`/update-spec` の対象）

- `docs-next/docs/spec/api-spec.md` §`GET /api/resources`：`keyword` パラメータと挙動
- `docs-next/docs/spec/screen-spec.md` §`/resources`：キーワード入力欄
- `docs-next/docs/spec/requirements.md` §UC-02：`RES-09`〜`RES-12` の追加
