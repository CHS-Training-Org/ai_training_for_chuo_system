# Requirements: リソース一覧の検索・フィルタ追加

## Intent Analysis Summary

- **User Request**: 課題シート `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md` を参照して計画を作成する。`/aidlc` で進める。
- **Request Type**: Enhancement（既存機能 UC-02 の拡張）
- **Scope Estimate**: Multiple Components（バックエンドの 3 レイヤーとフロントエンドの 3 ファイル、仕様書 2 件）
- **Complexity Estimate**: Simple から Moderate
- **Requirements Depth**: Standard（課題シートの要件は明確だが、検索文字列の扱い、設計方式、要件 ID の重複に確認が必要だった）

## Clarifying Questions と回答

| # | 質問 | 回答 |
|---|------|------|
| 1 | `%` と `_` の扱い | `%`・`_`・エスケープ文字をエスケープし、文字として検索する（セキュリティ観点の見立てを提示したうえで、ユーザーが確定） |
| 2 | スペース区切りの複数語 | 前後の空白を除いた全体を 1 つの文字列として部分一致する |
| 3 | キーワードの長さ上限 | 100 文字。超えたら 400 エラー（`VALIDATION_ERROR`） |
| 4 | バックエンドの実装方式 | JPA の `Specification` |
| 5 | Security Baseline | 適用しない |
| 6 | Resiliency Baseline | 適用しない |
| 7 | Property-Based Testing | 一部に適用する（Partial。`PBT-02`・`PBT-03`・`PBT-07`・`PBT-08`・`PBT-09` を必須の制約とする） |

## 前提（質問せずに置いた既定。承認時に変更できる）

- キーワードの前後の空白は取り除く。取り除いた結果が空なら、未指定として扱う（課題シートの「空にして絞り込むと条件が解除される」を成り立たせるため）。
- 検索対象は `resources.name` と `resources.description` のみ。`location` は含めない（課題シートの要件どおり）。
- `description` が `NULL` のリソースは、`name` が一致すれば検索結果に含める。`NULL` を理由に落とさない。
- 大文字小文字の区別をしない比較は、`LOWER(列) LIKE LOWER(パターン)` とする（テストの DB は H2 の PostgreSQL モードで、PostgreSQL 専用の `ILIKE` は使えないため）。全角と半角の正規化はしない。
- 並び順は変えない（ソートは別の課題 `resource-list-sort.md` の範囲）。
- テストの範囲は、バックエンドは課題シートの必須（検索ロジックのユニットテスト）に加えて、`ResourceControllerTest` で H2 上の実クエリを検証する。フロントエンドは `listResourcesAction` が `keyword` をクエリに載せることを既存のユニットテストと MSW で確認する。Playwright の E2E は追加しない。
- 追加の画面は作らない。`admin/resources` と `reservations/new` に検索欄は追加しない（`keyword` は任意のパラメータで、これらの呼び出しには影響しない）。

## Functional Requirements

要件 ID は、この作業文書の中だけで通用する `KW-01` から `KW-07` とする。課題シートの `RES-01` から `RES-04` は、`requirements.md` の既存の UC-02 の同じ ID と重複し、`RES-05` から `RES-08` も UC-08 で使用済みのため、`spec/` の ID とは紛らわしくならない別名にした。`requirements.md` は更新しないので、`spec/` への採番は行わない。

（2026-12-25 修正）承認後に、ユーザーの判断で次の 2 点を変更した。当初は `RES-09` から `RES-15` を仮割り当てし、`requirements.md` と課題シートを仕様書の更新対象に含めていた。

| # | 要件 | 課題シートの ID |
|---|------|------|
| KW-01 | `GET /api/resources` に任意のクエリパラメータ `keyword` を追加し、`resources.name` または `resources.description` への部分一致で結果を絞り込める | RES-01 |
| KW-02 | キーワード検索は大文字・小文字を区別しない | RES-02 |
| KW-03 | `ResourceFilterForm` にキーワード入力欄を追加し、「絞り込む」の送信時に `keyword` を URL パラメータとして付ける。空にして送信すると、`keyword` が URL から外れ、条件が解除される | RES-03 |
| KW-04 | キーワードは、カテゴリ、空き確認期間（`from` / `to`）、ロール別の有効フラグの条件と AND で組み合わさる | RES-04 |
| KW-05 | キーワードは前後の空白を除いて扱い、空になれば未指定とする。`%`・`_`・エスケープ文字は文字として検索する。100 文字を超えると `400 Bad Request`（`code: VALIDATION_ERROR`）を返す。フロントエンドの入力欄にも 100 文字の上限を付ける | （追加） |
| KW-06 | `keyword` は、通常のページネーションの経路と、空き確認ありの経路（候補を全件取得して Java で絞る経路）の両方で効く。`totalElements` と `totalPages` は、絞り込み後の件数を表す。ページ移動でも `keyword` が保持される | （追加） |
| KW-07 | キーワードで絞り込んだ結果が 0 件のとき、一覧にその旨のメッセージを表示する。フォームの入力欄は、現在の `keyword` を初期値として表示する | （追加） |

`keyword` 未指定時の動作は既存と変わらない（全件取得）。

## Non-Functional Requirements

- **性能**: `keyword` 未指定時は既存と同等。`LIKE '%…%'` は索引が効かないため、キーワード指定時は全件走査になるが、現在のリソース数では許容する。
- **セキュリティ**（Security Baseline は適用しない）: SQL は文字列連結せず、`Specification` のパラメータとして束縛する。ワイルドカードのエスケープ（KW-05）で、`LIKE` パターンの組み立てを防ぐ。認可は変えない（ロールと有効フラグの条件が先に効き、キーワードは絞り込むだけ）。
- **保守性**: 4 レイヤー（domain、application、presentation、infrastructure）を守る。`Specification` による一本化で、`ResourceRepository` の派生クエリの組み合わせ増殖を避ける。Spotless と Checkstyle を通す。既存の派生クエリを削除するかは、設計ステージで決める（`ResourceRepository` の利用元を確認してから）。
- **テスト容易性**: エスケープ処理は副作用のない純粋関数として切り出す。
- **Property-Based Testing（Partial）**:
  - `PBT-09`: バックエンドの PBT フレームワークとして jqwik（JUnit 5 統合）を候補とし、依存に追加する。Spring Boot 4.0.6 が採用する JUnit Platform との互換性は未確認のため、NFR の確認ステージで検証する。フロントエンドに PBT の対象となる純粋関数は見当たらない（エスケープはバックエンド側）。
  - `PBT-03`（不変条件）: エスケープ後の文字列に、エスケープされていない `%`・`_` が残らない、など。
  - `PBT-02`（往復）: エスケープに対する逆変換が本番コードに無いため、テスト専用の逆変換を置くか、N/A とするかを設計ステージで判断する。
  - `PBT-07`（ジェネレーター）: `%`・`_`・`\`・Unicode・空白・日本語を含む検索文字列のジェネレーターを共通化する。
  - `PBT-08`（再現性）: 失敗時にシード値を出力する。CI で実行する。
  - 業務上重要な経路（大文字小文字、AND 条件、`NULL` の説明）には、PBT とは別に具体例のテストも置く（`PBT-10` の趣旨）。
- **CI**: `CI Backend`（test、spotlessCheck、checkstyleMain）と `CI Frontend` が通ること。

## 受入条件（課題シートに前提を加えたもの）

- キーワードで絞り込むと、名称または説明にそのキーワードを含む結果だけが表示される。大文字小文字は区別しない。
- キーワードを空にして「絞り込む」を押すと、キーワード条件が解除される。空白だけの入力も未指定として扱われる。
- カテゴリ、期間とキーワードを同時に指定すると、AND で絞り込まれる。ADMIN 以外には無効なリソースが出ない。
- `%` や `_` を含むキーワードが、文字として検索される。
- 101 文字以上のキーワードは `400`（`VALIDATION_ERROR`）になる。
- `keyword` 未指定時の動作は既存と変わらない。
- バックエンドの既存テストが引き続き pass し、検索ロジックのユニットテストが追加されている。

## 仕様書の更新対象（Spec-first。`/update-spec` で実装より先に更新する）

- `docs-next/docs/spec/api-spec.md` の `GET /api/resources`：`keyword` パラメータ、挙動、`400` の条件
- `docs-next/docs/spec/screen-spec.md` の `/resources`：キーワード入力欄、0 件のメッセージ
更新しないもの
- `docs-next/docs/spec/requirements.md`：課題シートの「更新が必要な spec」に含まれず、新しいユースケースや要件の本体も変わらない。具体的な挙動は `api-spec.md` が担う。このため `requirements.md` の RES-01 は「カテゴリでフィルタ」のままになる。
- `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`：ID の重複はこの作業以前からあり、業務要求の詳細は `api-spec.md` が担う。

## 範囲外

- `location` による検索、全文検索の索引、全角と半角の正規化
- ソート順の選択（`resource-list-sort.md`）
- `admin/resources` と `reservations/new` へのキーワード欄の追加
- 空き確認ありの経路の効率改善（全件取得）
- `ResourceFilterForm.tsx` にある既存の細かな冗長（`replace("T", "T")` など）
