# 要件定義：リソース一覧のキーワード検索

## Intent Analysis

- **User Request**：`/aidlc`（対象はビジネス要求シート `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`）
- **Request Type**：Enhancement（既存画面・API の拡張）
- **Scope Estimate**：Multiple Components（frontend と backend）
- **Complexity Estimate**：Simple
- **Depth**：Minimal から Standard（要件はシートで明確。未定点だけを確認した）

## 機能要件

| # | 要件 | 出典 |
|---|------|------|
| FR-01 | `GET /api/resources` に任意のクエリパラメータ `keyword` を追加し、`name` または `description` への部分一致で絞り込む | シート RES-01 |
| FR-02 | 大文字・小文字を区別しない | シート RES-02 |
| FR-03 | `ResourceFilterForm` にキーワード入力欄を追加し、「絞り込む」で URL パラメータ `keyword` を付与する | シート RES-03 |
| FR-04 | カテゴリ・期間の条件とは AND で組み合わせる | シート RES-04 |
| FR-05 | `%` と `_` は、ワイルドカードではなくただの文字として検索する | 確認質問の回答 |
| FR-06 | 前後の空白は全角空白を含めて取り除く。空になった場合は未指定と同じ扱いにする | 確認質問の回答 |
| FR-07 | 文字数の上限は設けない（長さの検証を追加しない） | 確認質問の回答 |
| FR-08 | 0 件のときの画面の文言は現状のまま変えない | 確認質問の回答 |

## 非機能要件・制約

- `keyword` 未指定のときの動作は変えない
- 既存テストが引き続き pass する
- 追加した検索ロジックのユニットテストを backend に追加する
- テスト（H2）と本番（PostgreSQL）の両方で同じ結果になる書き方にする
- ロール別の表示範囲（ADMIN 以外は有効リソースのみ）は、キーワード指定時も変えない
- 新しい依存ライブラリと DB マイグレーションは追加しない見込み

## 受入条件

- [ ] キーワードで絞り込むと、名称または説明にそのキーワードを含むリソースだけが表示される
- [ ] キーワードを空にして「絞り込む」を押すと、条件が解除される
- [ ] カテゴリ・期間・キーワードを同時に指定できる
- [ ] ページ送りしても条件が保持される
- [ ] `keyword` 未指定時の動作が変わらない
- [ ] `%` や `_` を入力すると、その文字を含むリソースだけが表示される
- [ ] 説明が未設定のリソースも、名称が一致すれば表示される
- [ ] 既存テストと追加テストが pass する

## 仕様への反映（Code Generation より前）

- `api-spec.md` の `GET /api/resources`：`keyword` と挙動を追記
- `screen-spec.md` の `/resources`：キーワード入力欄を追記
- `requirements.md`：追加する場合は `RES-09` 以降の番号を使う（シートの RES-01〜04 は既存の番号と重複するため）

## Extension Configuration

Security Baseline、Resiliency Baseline、Property-Based Testing はいずれも適用しない。
