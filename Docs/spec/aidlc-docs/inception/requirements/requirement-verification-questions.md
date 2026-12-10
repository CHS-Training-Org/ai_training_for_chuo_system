# 要件確認の質問（リソース一覧のキーワード検索）

対象シート: `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`（RES-01 から RES-04）

シートで決まっていない点を確認します。各質問の `[Answer]:` の後に選択肢の記号（A、B など）を書いてください。「どちらでもよい」と答える場合は、AI の推奨（各質問の最初の選択肢）で進めてよいかを書いてください。

## Question 1

キーワードの前後の空白は、どう扱いますか。

A) 前後の空白を除去して検索する。除去後に空文字なら、キーワード条件なしとして扱う（推奨）

B) 入力どおりに検索する（空白も検索対象に含める）

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 2

キーワードに空白区切りで複数の語が入ったときは、どう扱いますか。

A) 空白を含む文字列全体を 1 つの部分一致パターンとして扱う（推奨。シートの「部分一致」にそのまま対応する）

B) 空白で分割し、すべての語を含むリソースに絞り込む（AND 検索）

C) 空白で分割し、いずれかの語を含むリソースに絞り込む（OR 検索）

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 3

キーワードに LIKE のワイルドカード文字（`%` と `_`）が含まれていたときは、どう扱いますか。

A) リテラル文字として扱う（エスケープする）。`%` を入力したら、名前か説明に `%` を含むものだけが残る（推奨）

B) エスケープせず、ワイルドカードとして働くままにする

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 4

キーワードの最大文字数を制限しますか。

A) 100 文字を上限とし、超えたら 400 `VALIDATION_ERROR` を返す。フォームにも `maxLength` を付ける（推奨）

B) 制限しない

C) 上限は設けるが、100 文字以外にする（数値を [Answer]: の後に書く）

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 5

`description` が NULL のリソースの扱いはどうしますか。

A) 名前だけで判定する。名前が一致すれば、説明が NULL でも結果に含める（推奨）

B) 説明が NULL のリソースは、キーワード指定時には除外する

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 6

バックエンドの検索実装は、どの方式にしますか。現状は category と管理者かどうかの組み合わせで 4 つの派生クエリに分かれており、`keyword` を足すと 8 通りになります。

A) JPA の `Specification` で条件を組み立てる。分岐が増えず、シートの AI 活用ポイントにも沿う（推奨）

B) `@Query` でカスタム JPQL を書く（`keyword` の有無で NULL 判定を入れる）

C) 既存の派生クエリのまま `keyword` 付きのメソッドを増やす（8 通り）

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 7

`from` と `to`（空き確認期間）を指定したときの経路は、全候補を取得してから Java 側で重複判定し、手動でページネーションしています。`keyword` はこの経路にどう組み込みますか。

A) 候補を取得する時点（DB 側）で `keyword` と category で絞り、その後の重複判定とページネーションは既存のまま使う（推奨）

B) 重複判定のあと、Java 側で `keyword` を絞り込む

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 8

フロントエンドで「絞り込む」を押したときの挙動は、どうしますか。

A) `keyword` を URL パラメータに付け、ページ番号は 1 ページ目に戻す。空のときは `keyword` パラメータ自体を付けない（推奨）

B) 現在のページ番号を保ったまま `keyword` を付ける

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 9

今回の変更で、更新が必要な仕様書の範囲は、どこまでにしますか。

A) シートに書かれた `api-spec.md`（`GET /api/resources` の `keyword`）と `screen-spec.md`（`/resources` のフォーム）に加え、`requirements.md` に該当する要件があれば追記する（推奨）

B) シートに書かれた `api-spec.md` と `screen-spec.md` だけにする

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 10

結合テスト（Playwright）は、今回の範囲に含めますか。シートの受入条件にあるのは、バックエンドのユニットテストです。

A) 含めない。バックエンドのユニットテストと、フロントエンドの Vitest（フォームと Server Action）までにする（推奨）

B) 含める。`/resources` のキーワード検索を E2E でも確認する

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question: Security Extensions

Should security extension rules be enforced for this project?

A) Yes — enforce all SECURITY rules as blocking constraints (recommended for production-grade applications)

B) No — skip all SECURITY rules (suitable for PoCs, prototypes, and experimental projects)

X) Other (please describe after [Answer]: tag below)

[Answer]: B

## Question: Resiliency Extensions

Should the resiliency baseline be applied to this project?

これは設計時の方向づけとなるベストプラクティスの適用です。本番稼働の認証や、可用性・RTO・RPO の保証ではありません。

A) Yes — apply the resiliency baseline as directional best practices and design-time guidance

B) No — skip the resiliency baseline (suitable for PoCs, prototypes, and experimental projects where rapid iteration matters more than reliability)

X) Other (please describe after [Answer]: tag below)

[Answer]: B

## Question: Property-Based Testing Extension

Should property-based testing (PBT) rules be enforced for this project?

A) Yes — enforce all PBT rules as blocking constraints

B) Partial — enforce PBT rules only for pure functions and serialization round-trips

C) No — skip all PBT rules (suitable for simple CRUD applications, UI-only projects, or thin integration layers with no significant business logic)

X) Other (please describe after [Answer]: tag below)

[Answer]: C
