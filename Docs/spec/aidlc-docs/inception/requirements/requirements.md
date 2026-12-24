# 要件定義: リソース一覧のキーワード検索

## Intent Analysis Summary

- **User Request**: ビジネス要求シート「リソース一覧の検索・フィルタ追加」（Issue #23、初級）を AI-DLC で実装する（STEP-04）
- **Request Type**: Enhancement（UC-02 リソース一覧・空き確認の拡張）
- **Scope Estimate**: Multiple Components（BE 3 クラス + FE 3 ファイル + 仕様書 2 ファイル）
- **Complexity Estimate**: Simple
- **Requirements Depth**: Standard
- **User Stories**: 実行しない（ユーザーの判断）
- **入力**: `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`、Reverse Engineering 成果物、確認質問 9 問の回答と、承認前の変更依頼 3 点

## 用語と番号

シートの `RES-01〜04` は課題ごとのローカル番号で、`requirements.md`（要件定義）の `RES-01〜08` とは別である。本書ではシートの番号を「シート RES-0x」と書き、本書の要件には `FR-` を付ける。

## 機能要件

| # | 要件 | 由来 |
|---|------|------|
| FR-01 | `GET /api/resources` に任意のクエリパラメータ `keyword` を追加する。`resources.name` または `resources.description` に部分一致するリソースのみ返す。`description` が NULL のリソースは、`name` が一致すれば返す | シート RES-01 |
| FR-02 | 検索は大文字・小文字を区別しない（`LOWER` による比較） | シート RES-02 |
| FR-03 | `ResourceFilterForm` にキーワード入力欄を追加する。「絞り込む」送信時、入力があれば `keyword` を URL パラメータに付与する。URL の `keyword` を入力欄の初期値にする | シート RES-03 |
| FR-04 | カテゴリ・空き確認期間（`from`/`to`）・ロールによる可視範囲（ADMIN は inactive 含む、他は active のみ）と `keyword` を AND で組み合わせる。通常ページネーションの経路と、`from`/`to` 指定時の Java 側フィルタの経路の両方で効かせ、`totalElements` は絞り込み後の件数にする | シート RES-04 |
| FR-05 | `keyword` の前後の空白は除去する。ここでいう空白は、半角スペースとタブに加え、全角スペース（U+3000）を含む。除去後に空なら（全角スペースのみ、半角と全角の混在を含む）未指定として扱い、全件を返す。入力欄を空にして送信すると `keyword` が URL から外れ、条件が解除される | 確認質問 Q1、受入条件、変更依頼 1 |
| FR-06 | 空白を含む入力は、全体を 1 つの文字列として部分一致する。空白で語を分割しない | 確認質問 Q2 |
| FR-07 | 入力に含まれる `%`、`_`、およびエスケープ文字は、ワイルドカードではなくリテラルの文字として検索する | 確認質問 Q3 |
| FR-08 | `keyword` の長さに上限は設けない。長さの検証コードは追加しない | 確認質問 Q4 |
| FR-09 | `keyword` 未指定時の動作は既存と変わらない | 受入条件 |
| FR-10 | 「絞り込む」送信は `page` を付けずに遷移するため、最初のページに戻る。2 ページ目以降への遷移では、既存の `PaginationNav` が `keyword` を含む searchParams を引き継ぐ（変更不要。実装時に確認する） | Reverse Engineering の所見 |

## 非機能要件

| # | 要件 |
|---|------|
| NFR-01 | 検索条件は JPA の `Specification`（パラメータ化されたクエリ）で組み立てる。文字列連結で SQL を組み立てない（確認質問 Q5。Security Baseline 拡張は無効だが、パラメータ化は実装方式として満たされる） |
| NFR-02 | 既存の派生クエリ 6 本と、既存テスト（`ResourceServiceTest` 等）の期待結果は変えない |
| NFR-03 | 実装は 4 レイヤー（domain / application / presentation / infrastructure）の依存方向を守る。Specification の定義位置は設計ステージで決める |
| NFR-04 | 新しい外部ライブラリ・Flyway マイグレーションを追加しない（`resources` に全文検索用インデックスは作らない。件数が増えて問題になった時点の別課題とする） |
| NFR-05 | Spotless・Checkstyle（BE）、oxlint・oxfmt（FE）、既存の BE・FE テストが pass する |
| NFR-06 | 大文字・小文字の無視は DB の `LOWER` に依存する。全角英字と半角英字の同一視（正規化）は対象外 |
| NFR-07 | 空白の除去は BE が正とする（FE の除去は URL を簡潔にするための補助）。Java の `String.trim()` は U+0020 以下の文字しか除去せず全角スペースが残るため、全角スペースも除去できる方法（`String.strip()` など）を使う。FE の `String.prototype.trim()` は全角スペースを除去する |

## テスト要件

検索の意味（どのリソースが返るか）は、実 DB の `LIKE` と `LOWER` の挙動に依存する。`ResourceServiceTest` は Mockito で Repository を差し替えるため、この挙動を確認できない。そこで、検索の意味の検証は `ResourceControllerTest`（H2 の実 DB）で行い、`ResourceServiceTest` は Service 自身の責務に絞る。

- **BE `ResourceControllerTest`（H2 の実 DB、`keyword` を渡した `GET /api/resources`）**: 名称一致、説明一致、`description` が NULL のリソース、大文字小文字無視、`%` と `_` のリテラル扱い、カテゴリとの AND、`from`/`to` との AND、ロール別の可視範囲（非 ADMIN は inactive を含めない、ADMIN は含める）、`keyword` 未指定で全件、全角スペースのみで全件、一致なしで 0 件、`totalElements` が絞り込み後の件数であること
- **BE `ResourceServiceTest`（Mockito）**: `keyword` の有無による経路の分岐（指定なし、指定あり、`from`/`to` 指定時のそれぞれで、呼ぶ Repository の経路が変わること）、前後空白の正規化（前後の半角・全角スペースが除去されること、空白のみは未指定と同じ経路になること）。Repository に渡る値の検証方法は設計ステージで決める
- **BE テストデータの制約**: `ResourceControllerTest` の既存テスト（`create_adminWithValidRequest_returns201WithResourceResponse`）は「新会議室」（説明「新しい会議室」）を削除せずに残す（`BaseControllerTest` が `@Transactional` ではないため）。`keyword` のテストデータは、この「新会議室」と既存データの名前・説明に一致しない文字列にする。残存データの影響を受けないよう、件数の厳密な比較より、自分が入れたリソースの有無で検証する。既存テストの修正はスコープ外とする
- **FE `resources.test.ts`**: `keyword` を渡すと API クエリに載るケースと、未指定・空文字なら載らないケースを追加する（確認質問 Q6）
- Playwright の E2E は新設しない。`/resources` 画面の動作は、開発専用ロール別ログインで手動確認する
- 仕様書のビルド確認は、ローカルでは docs コンテナが `npm ci` で失敗して `bash scripts/build-docs.sh` を実行できないため、PR の CI（Docs Check (docs-next)）で代替する
- Property-Based Testing は適用しない（確認質問 Q9）

## 仕様書の更新対象（Spec-first）

更新対象は `api-spec.md` と `screen-spec.md` の 2 ファイルに限る。

- `docs-next/docs/spec/api-spec.md` §`GET /api/resources`：`keyword` パラメータ、挙動（前後の空白（全角スペース含む）除去、空白のみは未指定、リテラル扱い、AND 条件）
- `docs-next/docs/spec/screen-spec.md` §`/resources`：フィルタフォームのキーワード入力欄
- `docs-next/docs/spec/requirements.md` は更新しない（確定。シートの「影響範囲」に含まれないため）

## スコープ外

- ソート順の選択（別課題 `resource-list-sort`）
- 空白区切りの複数語 AND 検索、全角・半角の正規化、全文検索インデックス
- 検索結果 0 件時の専用メッセージ（既存の「リソースがありません。」のまま）
- `ResourceFilterForm.tsx` の既存の不要コード（未使用の依存、無意味な `replace`）の整理

## 拡張機能の設定

| Extension | Enabled |
|---|---|
| Security Baseline | No |
| Resiliency Baseline | No |
| Property-Based Testing | No |

## 要約

名称・説明への大文字小文字を区別しない部分一致検索を、BE の `keyword` パラメータと FE のフォーム入力欄として追加する。実装は `Specification`、既存のカテゴリ・期間・ロール条件と AND。前後の空白（全角スペース含む）は除去し、`%` `_` はリテラル扱いとする。
