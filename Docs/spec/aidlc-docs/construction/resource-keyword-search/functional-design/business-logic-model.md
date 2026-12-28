# Business Logic Model: resource-keyword-search

## 全体の流れ

```mermaid
flowchart TD
  A["GET /api/resources keyword あり or なし"] --> B["Controller: from と to の片方だけなら 400"]
  B --> C["Service.list: keyword を正規化"]
  C --> D{"正規化後に keyword はあるか"}
  D -->|なし| E["既存の経路 派生クエリ 変更なし"]
  D -->|あり| F["検索条件 Specification を組み立てる"]
  F --> G{"from と to は両方あるか"}
  G -->|なし| H["findAll spec と pageable でページ取得"]
  G -->|あり| I["findAll spec で全候補を取得"]
  I --> J["占有予約のあるリソースを除外"]
  J --> K["手動でページ分割"]
  H --> L["ResourceResponse の Page を返す"]
  K --> L
  E --> L
```

長さの検証（101 文字以上で 400）は、正規化と同じ場所で行う（`business-rules.md` の BR-02）。

## ステップごとの振る舞い

### 1. キーワードの正規化
入力は、リクエストの `keyword`（`null` 可）。
1. `null` なら、キーワードなし。NUL 文字を含めば `ValidationException`（BR-13）。
2. 前後の空白を除く（全角スペースを含む）。
3. 空になれば、キーワードなし。
4. 100 文字を超えれば、`ValidationException`（`400`、`VALIDATION_ERROR`）。
5. それ以外は、正規化済みキーワード。

### 2. 検索パターンの作成
正規化済みキーワードを小文字にし、`\`、`%`、`_` をこの順でエスケープして、前後に `%` を付ける。
例：`100%_ABC` は `%100\%\_abc%` になる。

### 3. 検索条件の組み立て（`keyword` あり）
次の条件を AND で結ぶ。
- カテゴリが指定されていれば、`category = :category`
- ADMIN 以外なら、`is_active = true`
- `LOWER(name) LIKE :pattern ESCAPE '\'` または `LOWER(description) LIKE :pattern ESCAPE '\'`

`description` が `NULL` のときは、後半の条件が不明（NULL）になるが、OR のもう一方が真なら全体は真になる。名称だけが一致するリソースは結果に含まれ、どちらにも一致しないリソースは含まれない。

### 4. 経路の選択（`keyword` あり）
- `from` と `to` がない：`findAll(spec, pageable)`。`Page` をそのまま返す。
- `from` と `to` がある：`findAll(spec)` で全候補を取得し、占有予約のあるリソースを除外して、手動でページ分割する（既存の `listWithAvailabilityFilter` と同じ手順。候補の取得元だけが違う）。

### 5. `keyword` なし
既存の派生クエリの経路をそのまま使う。変更しない。

## `ResourceService.list` のシグネチャ

既存のテスト（`ResourceServiceTest`）が 5 引数の `list(category, from, to, isAdmin, pageable)` を呼んでいる。無修正で通すために、5 引数の版を残し、`keyword` なしで 6 引数の版に委譲する。`Controller` は 6 引数の版を呼ぶ。

## 経路間の整合（`keyword` の有無で結果が食い違わないこと）

同じカテゴリ、ロール、期間の条件で、次の関係が成り立つ。
- `keyword` ありの結果の集合は、`keyword` なしの結果の集合の部分集合である。
- 全件に一致するキーワード（たとえば全リソースに共通する文字）を使うと、2 つの集合は一致する。

この関係は、DB を使う結合テスト（`ResourceControllerTest`）で、具体的なシードを使って確認する。

## テスト可能な性質（PBT-01）

`PBT-01` は助言（Partial）だが、`PBT-02`・`PBT-03`・`PBT-07` が必須のため、設計に織り込む。

| 対象 | 性質 | 分類 | 関連ルール |
|------|------|------|-----------|
| `escapeLike(s)` | テスト専用の逆変換 `unescape` を使うと、`unescape(escapeLike(s)) == s` | Round-trip | PBT-02（必須） |
| `escapeLike(s)` | 結果が `^(?:[^%_\\]\|\\[%_\\])*$` に一致する（エスケープされていない特殊文字が残らない） | Invariant | PBT-03（必須） |
| `escapeLike(s)` | 特殊文字を含まない `s` では結果が `s` と同じ。長さは `s` の長さに特殊文字の数を足したものになる | Invariant | PBT-03（必須） |
| `escapeLike(s)` | テスト専用の LIKE 照合（正規表現に変換）で、`"%" + escapeLike(s) + "%"` が `t` に一致することと、`t.contains(s)` が同値 | Oracle | PBT-05（助言。実装の手間が小さければ入れる） |
| `normalize(raw)` | 2 回適用しても結果が同じ | Idempotence | PBT-04（助言） |
| `normalize(raw)` | 結果があれば、前後に空白がなく、長さが 1 以上 100 以下。長さが 100 を超える入力は例外になる | Invariant | PBT-03（必須） |

PBT の対象外
- `ResourceSpecifications`（検索条件）、`ResourceService.list` の経路：DB への依存があるため、PBT の対象とせず、H2 上の具体例のテストで確認する。
- フロントエンドの入力処理：判断の分岐が少なく（前後の空白を除くだけ）、ユニットテストで足りる。

### ジェネレーターの方針（PBT-07）
- 検索文字列のジェネレーターを 1 つ、テスト用ユーティリティとして共通化する（置き場所は Code Generation の計画で決める）。
- 文字の候補：英大文字小文字、数字、`%`、`_`、`\`、半角スペース、全角スペース、タブ、ひらがな、カタカナ、漢字、絵文字（サロゲートペア）。
- 長さ：0 から 150。境界値として、空、特殊文字だけ、空白だけ、ちょうど 100、101 を含める。
- 特殊文字を普通の文字より高い確率で出す（偏りを持たせる）。

### 具体例のテスト（PBT-10 の趣旨）
重要な経路（大文字小文字、AND 条件、`NULL` の説明、`%` の文字検索、101 文字で 400）は、PBT とは別に、具体値の例で確認する。
