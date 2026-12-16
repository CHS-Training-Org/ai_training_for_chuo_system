# Functional Design 計画: resource-keyword-search

作業単位: リソース一覧のキーワード検索（課題シート `resource-list-filter.md`、Issue #23）。Units Generation をスキップしたため、単位は 1 つです。

## 計画

- [x] Step 1: 作業単位の文脈を把握する（要件定義書 FR-01〜12、Reverse Engineering の成果物）
- [x] Step 2: この計画を作成する
- [x] Step 3: 質問に回答してもらう（下記 3 問）
- [x] Step 4: 回答に曖昧さがないかを分析する
- [x] Step 5: `business-logic-model.md` を作成する（検索の流れと、各条件の組み合わせ）
- [x] Step 6: `business-rules.md` を作成する（キーワードの正規化、部分一致、エスケープ、AND 条件の規則）
- [x] Step 7: `domain-entities.md` を作成する（`Resource` と、検索条件の概念）
- [x] Step 8: `frontend-components.md` を作成する（フォームと一覧ページの構成）
- [x] Step 9: 完了メッセージを提示し、承認を得る

## 質問

要件定義書で決まっていない、設計上の判断です。

## Question 1

キーワードによる検索条件の組み立て方式は、どうしますか。課題シートが、設計判断として挙げている論点です。

現状の `ResourceRepository` は、条件の組み合わせごとに派生クエリメソッド 6 本（Page 版と List 版）を持っています。キーワードを足すと、組み合わせが 8 通り以上に増えます。

A) JPA の `Specification` で検索条件を組み立て、キーワードが指定されたときだけ使う。未指定のときは、既存の派生クエリメソッドをそのまま使う（既存の挙動とテストへの影響が最小）

B) JPA の `Specification` に統一する。キーワードの有無にかかわらず、一覧の取得はすべて `Specification` で行い、既存の派生クエリメソッドは使わなくなる（見通しは良くなるが、既存の Service テストのスタブを広く書き換える）

C) `@Query` で、カスタム JPQL を書く。条件ごとに「パラメータが null なら無視する」形で 1 本にまとめる

D) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 2

「空文字は条件未指定として扱う」判定は、どの層で行いますか。

A) Service（`ResourceService`）で行う。Controller は受け取った値をそのまま渡す（業務ルールを Service に集める）

B) Controller（`ResourceController`）で行い、Service には、null か有効なキーワードだけを渡す

C) Other (please describe after [Answer]: tag below)

[Answer]: B

## Question 3

キーワード入力欄は、フィルタフォームのどこに置きますか。

A) フォームの先頭に、1 行分の幅で置く（カテゴリ、開始日時、終了日時の 3 項目の上）

B) カテゴリ、開始日時、終了日時と同じ行に並べる（4 項目の横並び）

C) Other (please describe after [Answer]: tag below)

[Answer]: A
