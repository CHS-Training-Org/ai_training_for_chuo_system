# 要件定義書: リソース一覧のキーワード検索

## Intent Analysis

- **User Request**: リソース一覧にキーワード検索を追加したい（課題シート `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`、Issue #23）
- **Request Type**: Enhancement（既存機能の拡張。UC-02 リソース一覧・空き確認の拡張）
- **Scope Estimate**: Multiple Components（backend と frontend、spec）
- **Complexity Estimate**: Simple から Moderate
- **Requirements Depth**: Standard
- **Input**: 課題シートの要件 RES-01〜04 と受入条件、Reverse Engineering の成果物、`requirement-verification-questions.md` への回答

## 確認した決定事項（質問への回答）

| # | 論点 | 決定 |
|---|---|---|
| Q1 | キーワードの前後の空白 | 除去しない。入力された文字列をそのまま検索に使う。空文字（`""`）は条件未指定、空白を含む文字列は、その空白も含めてフィルタリングする（追加確認で確定） |
| Q2 | `%` `_` `\` の扱い | 文字そのものとして扱う（LIKE のワイルドカードにしない） |
| Q3 | キーワードの長さの上限 | 設けない |
| Q4 | 0 件のときの表示 | キーワードまたは期間を指定して 0 件のときは「条件に一致するリソースがありません。」に統一する |
| Q5 | Security Baseline | 適用しない |
| Q6 | Resiliency Baseline | 適用しない |
| Q7 | Property-Based Testing | 適用しない |

## Functional Requirements

課題シートの要件 ID（RES-01〜04）は、ベース要件の RES-01〜08（`docs-next/docs/spec/requirements.md`）と番号が重なるため、ここでは FR-xx を使う。対応関係を併記する。

| ID | 要件 | 出典 |
|---|---|---|
| FR-01 | `GET /api/resources` は任意のクエリパラメータ `keyword` を受け取る | RES-01 |
| FR-02 | `keyword` は `resources.name` または `resources.description` への部分一致で結果を絞り込む。大文字・小文字を区別しない。`description` が null の行は名称だけで判定する | RES-01、RES-02 |
| FR-03 | `keyword` は、既存の `category`、`from` / `to`（空き確認）、ロール別の有効フラグの条件と AND で組み合わさる。ADMIN は無効なリソースも対象に含み、それ以外のロールは有効なリソースのみを対象とする | RES-04 |
| FR-04 | `keyword` が未指定のときの動作は、従来と変わらない（全件取得） | 受入条件 |
| FR-05 | `keyword` は前後の空白を除去せずにそのまま検索に使う。空文字（`""`）は条件未指定として扱う。空白を含む文字列（空白だけの文字列を含む）は、その空白も含めて部分一致でフィルタリングする | Q1、追加確認、受入条件 |
| FR-06 | 検索語に含まれる `%` `_` `\` は、LIKE のワイルドカードではなく、文字そのものとして扱う | Q2 |
| FR-07 | `keyword` の長さに上限は設けない | Q3 |
| FR-08 | `ResourceFilterForm` にキーワード入力欄を追加する。「絞り込む」の送信時に `keyword` を URL パラメータとして付与する。欄が空のときはパラメータを付けず、キーワード条件を解除する | RES-03、受入条件 |
| FR-09 | キーワードの入力値は、絞り込み後の画面で入力欄に残る。ページ送りの URL にも `keyword` が引き継がれる | 導出（URL パラメータ方式から） |
| FR-10 | キーワードまたは期間を指定して結果が 0 件のとき、「条件に一致するリソースがありません。」と表示する。どちらも指定せず 0 件のときは「リソースがありません。」のままとする | Q4 |
| FR-11 | 実装より先に、`api-spec.md`（`GET /api/resources` の `keyword`）と `screen-spec.md`（`/resources` のキーワード入力欄）を更新する | 課題シートの影響範囲、Spec-first |
| FR-12 | 追加した検索ロジックに対応する単体テストを backend に追加する。既存のテスト（`ResourceServiceTest` 等）は引き続き pass する | 受入条件 |

## Non-Functional Requirements

| ID | 要件 |
|---|---|
| NFR-01 | 互換性: `keyword` は任意パラメータで、既存のクライアントと既存の呼び出しは影響を受けない |
| NFR-02 | 性能: `keyword` による絞り込みは DB 側の検索条件で行い、アプリケーション側で全件を読み込んでから絞り込む方式にしない。期間指定（`from` / `to`）の空き判定は、既存どおり候補を取得してアプリ側で除外する |
| NFR-03 | 安全性: 検索語は、パラメータ化された問い合わせ（SQL 文字列への連結をしない）で DB に渡す。SQL インジェクションが成立しない構造にする |
| NFR-04 | 保守性: 4 レイヤー（domain / application / presentation / infrastructure）の責務分担を守る。テスト命名は `methodName_condition_expectedBehavior`（ADR-018）に従う |
| NFR-05 | 品質: `./gradlew test`、`spotlessCheck`、`checkstyleMain`、`pnpm test`、`pnpm lint`、`pnpm format:check` が通る |
| NFR-06 | 拡張ルール: Security Baseline、Resiliency Baseline、Property-Based Testing は適用しない（Q5〜Q7） |

## 確認済みの前提

1. **空文字と空白の扱い**（FR-05）: 課題シートの受入条件「キーワードフィールドを空にして『絞り込む』を押すと、キーワード条件が解除される」の「空」は、空文字（`""`）を指す。空白を含む入力は条件未指定にせず、空白も含めてフィルタリングする。2026-12-16 にユーザーが確認した。
2. **フロントエンドでも空白を除去しない**（FR-08）: Q1 の決定に合わせて、フォーム側でも入力値を trim しない。上記 1 と同じ方針である。

## 対象外

- ソート順の選択（別課題 `resource-list-sort.md`）
- 全文検索やインデックスの追加、検索結果の関連度順
- OpenAPI クライアントの自動生成（別課題）
- 管理画面（`/admin/resources`）への検索追加

## 影響を受ける既存コード（Reverse Engineering の成果物より）

- backend: `ResourceController`、`ResourceService`、`ResourceRepository`
- frontend: `resources/page.tsx`、`ResourceFilterForm.tsx`、`server/actions/resources.ts`
- テスト: `ResourceServiceTest`、`ResourceControllerTest`、`resources.test.ts`
- 仕様: `api-spec.md`、`screen-spec.md`
