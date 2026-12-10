# 要件定義書: リソース一覧のキーワード検索

## 意図分析の要約

- **ユーザー要求**: 「resource-list-filter の課題を AI-DLC で進めて」
- **対象シート**: `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`
- **要求タイプ**: Enhancement（UC-02「リソース一覧・空き確認」の拡張）
- **スコープ**: Multiple Components（バックエンドとフロントエンド）
- **複雑さ**: Moderate
- **要件の深さ**: Standard

## 確認質問の回答

回答の原本は `requirement-verification-questions.md`。

| 質問 | 決定 |
|---|---|
| Q1 空白の扱い | 前後の空白を除去する。除去後に空文字なら、キーワード条件なしとして扱う |
| Q2 複数語 | 空白を含む文字列全体を 1 つの部分一致パターンとして扱う |
| Q3 ワイルドカード | リテラル文字として扱う（エスケープする）。`%` と `_` は、文字そのものとして一致する |
| Q4 最大文字数 | 100 文字。超えたら 400 `VALIDATION_ERROR`。フォームに `maxLength` を付ける |
| Q5 `description` が NULL | 名前が一致すれば結果に含める |
| Q6 実装方式 | JPA の `Specification` で条件を組み立てる |
| Q7 `from`/`to` の経路 | 候補の取得時点（DB 側）で `keyword` と category を絞る。重複判定とページネーションは既存のまま |
| Q8 絞り込み時の挙動 | `keyword` を URL パラメータに付け、ページ番号は 1 ページ目に戻す。空のときは `keyword` を付けない |
| Q9 更新する仕様書 | `api-spec.md`、`screen-spec.md` に加え、該当する要件があれば `requirements.md` |
| Q10 結合テスト | 含めない。バックエンドのユニットテストと、フロントエンドの Vitest までにする |
| 拡張 | Security Baseline: No / Resiliency Baseline: No / Property-Based Testing: No |

## 機能要件

| # | 要件 | 出典 |
|---|---|---|
| FR-01 | `GET /api/resources` に任意のクエリパラメータ `keyword` を追加する。`resources.name` または `resources.description` への部分一致で絞り込む | RES-01 |
| FR-02 | 比較は大文字・小文字を区別しない | RES-02 |
| FR-03 | `keyword` の前後の空白を除去する。除去後に空文字なら、`keyword` 未指定と同じに扱う | Q1 |
| FR-04 | 空白を含むキーワードは、全体を 1 つの部分一致パターンとして扱う（語に分割しない） | Q2 |
| FR-05 | `%`、`_`、およびエスケープ文字自身は、リテラル文字として扱う（エスケープする）。`%` を入力したら、名前か説明に `%` を含むリソースだけが残る | Q3 |
| FR-06 | `keyword` が 100 文字を超えたら、400 `VALIDATION_ERROR` を返す | Q4 |
| FR-07 | `description` が NULL のリソースも、名前が一致すれば結果に含める | Q5 |
| FR-08 | `category`、`from`/`to`、`keyword` は AND 条件で組み合わせられる | RES-04 |
| FR-09 | `keyword` 未指定時の動作は、既存と変わらない（全件取得） | 受入条件 |
| FR-10 | ADMIN は inactive を含み、それ以外は active のみという既存のロール別の扱いを保つ。`keyword` はその上にかかる | 既存仕様 |
| FR-11 | `from`/`to` 指定時は、候補の取得時点（DB 側）で `keyword` と category を絞る。その後の重複判定と手動ページネーションは既存のまま使う | Q7 |
| FR-12 | `ResourceFilterForm` にキーワード入力フィールドを追加する。`maxLength` は 100 とする | RES-03、Q4 |
| FR-13 | 「絞り込む」の送信時に `keyword` を URL パラメータに付け、ページ番号は 1 ページ目に戻す。空のときは `keyword` パラメータ自体を付けない | RES-03、Q8 |
| FR-14 | `page.tsx` の SearchParams と `listResourcesAction` が `keyword` を受け渡す | 実装上の前提 |

## 非機能要件

| # | 要件 |
|---|---|
| NFR-01 | 4 レイヤーアーキテクチャ（domain / application / presentation / infrastructure）を守る |
| NFR-02 | 検索は `Specification` で実装し、category と管理者かどうかの分岐を派生クエリの組み合わせ（4 通りが 8 通り）にしない |
| NFR-03 | `keyword` はバインドパラメータとして渡し、クエリ文字列に連結しない（SQL インジェクション対策） |
| NFR-04 | 既存のテスト（`ResourceServiceTest`、`ResourceControllerTest` など）が引き続き pass する |
| NFR-05 | 追加した検索ロジックに対応するユニットテストをバックエンドに追加する。フロントエンドは Vitest で、フォームと Server Action を確認する |
| NFR-06 | lint とフォーマット（`oxlint`/`oxfmt`、Spotless/Checkstyle）を通す |

## 範囲外

- 結合テスト（Playwright）。Q10 で含めないと決定した
- 複数語の分割検索（AND/OR 検索）
- ソート順の選択（別課題 `resource-list-sort`）
- 拡張（Security Baseline、Resiliency Baseline、Property-Based Testing）の適用

## 留意点

- **ワイルドカード（Q3）**: `%` と `_` はエスケープして、文字そのものとして検索する。バックエンドのユニットテストに、`%` と `_` を含むキーワードの検索を含める。`Specification` で LIKE を組み立てるときは、エスケープ文字を明示する。
- **更新する仕様書（Q9）**: 実装より先に更新する。`api-spec.md`（`GET /api/resources` の `keyword`）、`screen-spec.md`（`/resources` のフォーム）、`requirements.md`（該当する要件があれば）。`/update-spec` で行う。
- **シートの受入条件との対応**: 6 項目すべてが FR-01 から FR-13 と NFR-04、NFR-05 に対応する。

## 受入条件（シートより）

- [ ] キーワードを入力して絞り込むと、リソース名または説明にそのキーワードを含む結果のみが表示される
- [ ] キーワードフィールドを空にして「絞り込む」を押すと、キーワード条件が解除される
- [ ] カテゴリ・期間フィルタとキーワードを同時に指定できる（AND 条件で絞り込まれる）
- [ ] `keyword` パラメータ未指定時の動作は既存と変わらない（全件取得）
- [ ] バックエンドの既存テスト（`ResourceServiceTest` 等）が引き続き pass する
- [ ] 追加した検索ロジックに対応するユニットテストをバックエンドに追加する
