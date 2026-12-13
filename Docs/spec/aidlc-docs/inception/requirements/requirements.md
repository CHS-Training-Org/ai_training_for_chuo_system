# Requirements — リソース一覧のキーワード検索

## Intent Analysis

- **User Request**: リソース一覧画面（`/resources`）にキーワード検索を追加する（Issue #23、課題シート `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`）
- **Request Type**: Enhancement（既存の UC-02 の拡張）
- **Scope Estimate**: Multiple Components（backend の presentation / application / domain、frontend の画面と BFF、仕様書）
- **Complexity Estimate**: Simple
- **Depth**: Standard（要件は明確だが、入力の正規化とエッジケースを定める必要がある）

## 機能要件

| # | 要件 | 出典 |
|---|---|---|
| FR-01 | `GET /api/resources` に任意のクエリパラメータ `keyword`（string）を追加する | RES-01 |
| FR-02 | `keyword` は `resources.name` または `resources.description` への部分一致で絞り込む（どちらかに含まれれば一致） | RES-01 |
| FR-03 | 大文字・小文字を区別しない。`ILIKE` は使わず、両辺を小文字にして比較する（H2 のテストでも同じ動作にするため） | RES-02 |
| FR-04 | `category`・`from`/`to`・`keyword` は AND 条件で組み合わせる。from/to 指定時（Java 側で空きを判定する経路）にも keyword を効かせる | RES-04 |
| FR-05 | `keyword` は前後の空白を除いて扱う。除いた結果が空（未指定・空文字・空白のみ）の場合は「条件なし」とし、keyword 未指定時と同じ結果を返す（400 にはしない） | 確認依頼への回答 |
| FR-06 | `%` `_` `\` は文字そのものとして検索する（エスケープする）。ワイルドカードとしては効かせない | 判断事項 A |
| FR-07 | `description` が NULL のリソースも、`name` が一致すれば結果に含める | 判断事項 |
| FR-08 | ロール別の可視範囲は変えない（ADMIN は無効リソースを含み、それ以外は有効のみ） | 現状維持 |
| FR-09 | `ResourceFilterForm` にキーワード入力欄（ラベル「キーワード」、プレースホルダー「リソース名・説明で検索」）を追加する。送信時に前後の空白を除き、空でなければ `keyword` を URL パラメータに付ける。空なら付けない（キーワード条件の解除） | RES-03・FR-05 |
| FR-10 | `/resources` を開き直したときやページを再読み込みしたときに、URL の `keyword` を入力欄の初期値に入れる | RES-03 |
| FR-11 | ページ送り（前へ／次へ）で `keyword` を保つ。`PaginationNav` は `page` 以外のクエリを引き継ぐので、`page.tsx` が `keyword` を searchParams として受け取れば満たせる | 確認依頼への回答 |
| FR-12 | フォームを送信すると 1 ページ目に戻る（既存の動作を保つ） | 現状維持 |
| FR-13 | keyword を指定して 0 件のときは「条件に一致するリソースがありません。」と表示する。from/to だけ、または条件なしのときの文言は今のまま | 判断事項 B |
| FR-14 | 「リセット」で keyword も消える（既存の `router.push("/resources")` で満たせる） | 現状維持 |

## 非機能要件

| # | 要件 |
|---|---|
| NFR-01 | keyword 未指定時の結果・件数・ページングは変更前と同じ（受入条件「既存と変わらない」） |
| NFR-02 | 既存テスト（`ResourceServiceTest`・`ResourceControllerTest` ほか）が引き続き pass する。スタブの書き換えは許すが、検証している振る舞いは変えない |
| NFR-03 | 検索ロジックのユニットテストを追加する。部分一致・大文字小文字・AND・NULL の description・空白のみ・`%` の扱いは、実 DB（H2）を通すテストで確かめる |
| NFR-04 | 4 レイヤー構成を守る。検索条件の組み立ては domain 層に置く |
| NFR-05 | DB スキーマは変えない（インデックスの追加もしない。部分一致は前方一致でないため B-tree が効かず、件数も少ない） |
| NFR-06 | keyword の長さに上限は設けない（`name` は最大 100 文字。上限が要ると判断したら Request Changes で指示する） |

## 仕様書の更新範囲（Spec-first、実装より先）

- `docs-next/docs/spec/api-spec.md` §`GET /api/resources`：パラメータ表に `keyword`、リクエスト例、FR-02〜FR-07 の挙動を注記
- `docs-next/docs/spec/screen-spec.md` §`/resources`：UI 要素の表にキーワード入力欄、FR-11・FR-13 の挙動
- `docs-next/docs/spec/requirements.md` §UC-02：機能要件にキーワード検索を 1 行追加（判断事項 C）

## 判断事項（AI が推奨案で決めたもの。承認時に変更可）

| ID | 論点 | 決めた内容 | 他の選択肢 |
|---|---|---|---|
| A | `%` `_` の扱い | 文字として検索する | ワイルドカードとして効かせる |
| B | 0 件のときの文言 | keyword があるときだけ専用の文言 | 今の文言のまま |
| C | 仕様書の範囲 | UC-02 にも追記 | 課題シートどおり 2 ファイルだけ |
| D | Extension | Security / Resiliency / PBT はいずれも無効 | 有効にする |

D の理由：既存の認可・入力経路を変えない読み取り専用の検索で、新しい外部連携も状態も持たない。PBT は FR-05・FR-06 の正規化に効く余地があるが、課題の工数（2〜3 時間）に対して過大なので、例示ベースのテストで足りる。

## 対象外

- ソート順の選択（後続課題 `resource-list-sort.md`）
- 全文検索や形態素解析、`location` 列の検索
- from/to 経路の全件取得の効率化
- E2E テストの追加
