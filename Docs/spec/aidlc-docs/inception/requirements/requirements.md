# Requirements

## Intent Analysis Summary

- **User Request**: resource-list-filter の課題を AI-DLC で進める（ビジネス要求シート: `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`）
- **Request Type**: Enhancement（UC-02 リソース一覧・空き確認の拡張）
- **Scope Estimate**: Multiple Components（backend と frontend。DB スキーマ変更なし）
- **Complexity Estimate**: Simple〜Moderate（要件は明確。既存の 2 つの取得経路への対応と、既存テストの更新が複雑さの源）
- **Requirements Depth**: Standard
- **Extensions**: Security Baseline、Resiliency Baseline、Property-Based Testing はすべて無効（Requirements Analysis で決定）

## Functional Requirements

シートの RES-01〜04 を、確認で決まった事項で具体化する。

注意: 下表の ID はシート内の番号である。`docs-next/docs/spec/requirements.md`（UC-02）にも RES-01〜04 があるが、別の要件（カテゴリ絞り込み等）を指しており衝突している。仕様書に追加するときは、次の空き番号 RES-09 の 1 行として、下表の RES-01〜04 を「キーワード検索」の 1 つの要件にまとめて記載する。以降、本ドキュメントでシートの番号を指すときは「シート RES-nn」と書く。

| ID | 要件 |
|---|---|
| RES-01 | `GET /api/resources` にクエリパラメータ `keyword`（任意）を追加し、`resources.name` または `resources.description` への部分一致で絞り込む |
| RES-02 | 比較は大文字・小文字を区別しない。テスト DB の H2 でも動くよう、`lower()` による比較で実現する（`ILIKE` は使わない） |
| RES-03 | `ResourceFilterForm` にキーワード入力欄を追加し、「絞り込む」送信時に `keyword` を URL パラメータへ付与する。入力済みのキーワードは再表示時に入力欄へ復元する |
| RES-04 | カテゴリ、空き確認期間（`from` / `to`）、キーワードは AND 条件で組み合わせられる |

### 確認で決まった振る舞い

- **空白の扱い**: 前後の空白（全角空白 U+3000 を含む）は除去する。除去後に空なら条件なしとして扱う。中の空白は通常の文字とし、キーワード全体を 1 つの文字列として部分一致させる（RES-01 の補足）
- **`%` と `_` の扱い**: LIKE のワイルドカードをエスケープし、通常の文字として検索する
- **`description` が null のリソース**: `name` だけで判定する（`description` が null でも `name` が一致すれば含む）
- **ロールとの関係**: 非 ADMIN は従来どおり `is_active = true` のみが対象。`keyword` はその上にかかる AND 条件で、結果が広がることはない
- **2 つの取得経路への適用**: `from` / `to` なしのページネーション経路と、`from` / `to` ありの全候補取得経路の両方で `keyword` を効かせる
- **ページ位置**: フォームの送信は `page` を持たない URL に遷移するため、検索条件を変えると 1 ページ目に戻る。ページ送りでは `keyword` が URL に保たれる

## Non-Functional Requirements

- **後方互換**: `keyword` 未指定、空文字、空白のみのときは、既存と同じ結果を返す（全件取得）。API の既存パラメータは変更しない
- **実装方式**: JPA Specification を採用する（ADR-012 に適合）。`ResourceRepository` に `JpaSpecificationExecutor` を追加し、カテゴリ、有効フラグ、`keyword` を独立した条件として組み合わせる。既存の派生クエリは、置き換えたものを削除してメソッドの増加を抑える
- **アーキテクチャ**: 4 レイヤーを守る。条件の組み立ては domain または application に置き、presentation に持ち込まない
- **テスト**: 検索ロジックのユニットテストをバックエンドに追加する。`ResourceServiceTest` など既存テストは pass させる
- **データベース**: スキーマ変更なし。Flyway のマイグレーションは追加しない
- **セキュリティ**: 拡張は無効だが、`keyword` はパラメータとして渡し（文字列連結で組み立てない）、ネイティブクエリは使わない（ADR-012）

## Spec Updates（Spec-first）

実装より先に次を更新する（`/update-spec` で行う）。

- `requirements.md`（要件定義）§UC-02 の機能要件表：RES-09 として、キーワード検索（`name` / `description` への大文字小文字を区別しない部分一致。既存フィルタと AND）を 1 行追加する。ID の衝突は上記の注意を参照
- `api-spec.md` §`GET /api/resources`：`keyword` のクエリパラメータ、部分一致・大文字小文字非区別・空白除去・ワイルドカードの扱いを追記
- `screen-spec.md` §`/resources`：UI 要素にキーワード入力欄を追記

`coding-conventions.md`（クエリ方針）は運営者が管理する共通規約のため、今回は変更しない。規約（派生クエリまたは JPQL）と ADR-012（Specification も優先対象）の記述の違いは、PR の任意メモで運営者に伝える。

## 受入条件（シートの転記）

- [ ] キーワードで絞り込むと、名前または説明に含む結果のみが表示される
- [ ] キーワード欄を空にして「絞り込む」を押すと、条件が解除される
- [ ] カテゴリ・期間・キーワードを同時に指定すると AND で絞り込まれる
- [ ] `keyword` 未指定時の動作は既存と変わらない
- [ ] バックエンドの既存テストが pass する
- [ ] 検索ロジックのユニットテストを追加する

## 要件の確認で追加した検証観点

- `%` や `_` を含むキーワードが文字どおりに検索される
- 大文字小文字違いで一致する（例: `ROOM` と `room` に相当する英字）
- `description` が null のリソースが `name` の一致で出る
- 空白のみのキーワードが条件なしになる
- `from` / `to` と `keyword` を同時に指定した経路でも絞り込める
- 非 ADMIN に inactive が出ない

## 確定した点（旧「未確定の点」）

ビジネス要求シートと `screen-spec.md` を確認し、どちらにも記載がなかったため、次のとおり決めた。

- **キーワードの最大長**: 付けない。入力欄に `maxLength` を設定せず、バックエンドにも長さの検証を追加しない。長い文字列でも検索は成功し、一致なしを返すだけである
- **一致なしのメッセージ**: 既存のまま変更しない（「リソースがありません。」。`from` / `to` 指定時は既存の時間帯用メッセージ）
