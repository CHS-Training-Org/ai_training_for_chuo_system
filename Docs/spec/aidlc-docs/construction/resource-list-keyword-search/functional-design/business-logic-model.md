# Business Logic Model: resource-list-keyword-search

## 入力と出力

- **入力**: `category`（任意）、`keyword`（任意、生の文字列）、`from`/`to`（任意、同時指定）、`isAdmin`、`pageable`
- **出力**: `Page<ResourceResponse>`（形は既存と同じ。`totalElements` は絞り込み後の件数）

## 処理の流れ（`ResourceService.list`）

```
1. keyword を正規化する           normalizeKeyword(keyword) -> kw（空なら null）
2. from と to が両方ある?
     はい -> 空きフィルタ経路     listWithAvailabilityFilter(category, kw, from, to, isAdmin, pageable)
     いいえ -> 通常経路           listPaginated(category, kw, isAdmin, pageable)
```

### 通常経路 `listPaginated`

```
kw が null  -> 既存の分岐（派生クエリ 6 本のうち該当するもの）。変更しない
kw がある   -> repository.findAll(ResourceSpecifications.search(category, kw, !isAdmin), pageable)
               結果を ResourceResponse に変換する
```

### 空きフィルタ経路 `listWithAvailabilityFilter`

```
1. 候補の全取得 fetchAllCandidates(category, kw, isAdmin)
     kw が null  -> 既存の分岐。変更しない
     kw がある   -> repository.findAll(ResourceSpecifications.search(category, kw, !isAdmin))（全件、ページなし）
2. 候補のうち占有予約と重なるリソースを除外する        既存のまま
3. 絞り込み後のリストを手動でページネーションする      既存のまま
```

`keyword` の絞り込みは手順 1 で DB が行い、占有の除外は手順 2 で Java が行う。2 つの条件は独立しているため、順序に関係なく AND と同じ結果になる。

## 経路の分岐表

| keyword（正規化後） | from/to | 呼ぶ Repository メソッド |
|---|---|---|
| なし | なし | 既存の派生クエリ（`findByIsActiveTrue(Pageable)` など） |
| なし | あり | 既存の派生クエリ（全件版）+ Java の占有除外 |
| あり | なし | `findAll(Specification, Pageable)` |
| あり | あり | `findAll(Specification)` + Java の占有除外 |

## Controller の責務（`ResourceController.list`）

- `keyword` を `@RequestParam(required = false) String` で受け取り、加工せずに Service へ渡す
- `from`/`to` の「片方のみは 400」の検査は既存のまま。`keyword` はこの検査に関係しない
- `keyword` の長さ・内容の検証はしない（FR-08）

## 起こり得る失敗と扱い

| 事象 | 扱い |
|---|---|
| `keyword` が全角スペースのみ | 正規化後に空。未指定と同じ経路（全件）。エラーにしない |
| `keyword` に `%` `_` `\` を含む | リテラルとして検索する（business-rules.md の BR-04） |
| 一致するリソースがない | 空のページ（`content: []`、`totalElements: 0`）。エラーにしない |
| `from` だけ指定（`to` なし） | 既存どおり 400。`keyword` の有無に関係しない |
