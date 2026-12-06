# Requirements

## Intent Analysis Summary

- **User Request**: resource-list-filter の課題を AI-DLC で進めて（STEP-04。Issue #23）
- **Request Type**: Enhancement
- **Scope Estimate**: Multiple Components（backend と frontend、仕様 2 ファイル）
- **Complexity Estimate**: Simple〜Moderate
- **Requirements Depth**: Standard（シートの要件が明確。未確定点は質問で解消済み）
- **Source**: `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`（RES-01〜04 と受入条件）

## Functional Requirements

| # | 要件 | 出典 |
|---|------|------|
| FR-1 | `GET /api/resources` に任意のクエリパラメータ `keyword` を追加し、`resources.name` または `resources.description` への部分一致で絞り込む | RES-01 |
| FR-2 | 検索は大文字・小文字を区別しない | RES-02 |
| FR-3 | `ResourceFilterForm` にキーワード入力欄を追加し、「絞り込む」送信時に `keyword` を URL パラメータへ付与する。空欄なら付与しない（条件解除） | RES-03 |
| FR-4 | カテゴリ・期間（from/to）・ロール別の有効/無効の絞り込みと、キーワードを AND で組み合わせる | RES-04 |
| FR-5 | `keyword` 未指定時の挙動は既存と変わらない | 受入条件 |
| FR-6 | 「リセット」で keyword も解除される。ページネーションのリンクは `keyword` を保持する | 追加（既存の URL パラメータ駆動の挙動に整合） |

## Decisions from Clarifying Questions

| 論点 | 決定 |
|------|------|
| `%` `_` | リテラルとして扱う（LIKE の特殊文字をエスケープ） |
| 空白 | 前後を trim。空白のみは未指定と同じ。全体を 1 つの部分文字列として検索（空白区切りの AND 検索はしない） |
| 文字数上限 | 設けない（既存の 400 系エラーは追加しない） |
| 0 件表示 | 既存の「リソースがありません。」のまま |
| 拡張機能 | Security Baseline・Resiliency Baseline・Property-Based Testing はすべて不適用 |

## Non-Functional Requirements

- **互換性**: 既存の `category` / `from` / `to` / `page` / `size` の挙動と、既存テストが変わらず pass する。
- **セキュリティ**: 認証・認可（全ロール認証必須、ADMIN のみ inactive 含む）を変えない。検索語は SQL に連結せず、バインドパラメータで渡す。
- **性能**: 件数規模は小さく、特別な性能要件はない。`from`/`to` 併用時は既存の Java 側フィルタ経路にも keyword を適用する（全件取得後に除外する既存構造は変えない）。
- **保守性**: 4 レイヤーを守る。Repository のメソッドが条件の組み合わせで増えないよう設計する（JPA Specification と `@Query` の比較は Application Design または Code Generation の計画で判断）。
- **テスト容易性**: BE のユニットテストを追加する。FE は Server Action と MSW のテストを更新する。

## Acceptance Criteria

シートの受入条件 6 件に加えて、次を確認する。

- [ ] `%` `_` を含む keyword がリテラルとして扱われる
- [ ] 大文字・小文字の違い、前後の空白があっても、同じ結果になる
- [ ] `from`/`to` と keyword の併用で AND になる（空き確認の経路でも keyword が効く）
- [ ] 非 ADMIN では inactive のリソースが keyword でも出ない
- [ ] ページ送りで keyword が保持される

## Spec Updates Required（Spec-first。Code Generation より前）

- `docs-next/docs/spec/api-spec.md` §`GET /api/resources`: `keyword` の仕様（部分一致・大文字小文字無視・trim・リテラル扱い）
- `docs-next/docs/spec/screen-spec.md` §`/resources`: キーワード入力欄の追加
- `docs-next/docs/spec/requirements.md` に該当する機能要件があれば追記（`/update-spec` で特定）

## Out of Scope

ソート順の選択（別課題 resource-list-sort）、`location` など name / description 以外の項目での検索、空白区切りの複数語検索、あいまい検索。
