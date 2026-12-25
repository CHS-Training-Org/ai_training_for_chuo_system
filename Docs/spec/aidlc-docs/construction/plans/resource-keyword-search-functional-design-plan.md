# Functional Design Plan: resource-keyword-search

単位 `resource-keyword-search` は、課題シート `resource-list-filter.md` の縦切り 1 件（バックエンドとフロントエンド）。Units Generation と Application Design は省略したため、単位の定義ファイルは作らず、要件定義書 `KW-01` から `KW-07` を入力とする。

## 計画

- [x] Step 1: 単位の文脈を把握する（`requirements.md`、`execution-plan.md`、`reverse-engineering/` の成果物、既存コード）
- [x] Step 2: キーワードの正規化とエスケープの契約を決める
- [x] Step 3: 検索条件（`Specification`）の組み立てと、2 つの経路での扱いを決める
- [x] Step 4: テスト可能な性質を洗い出す（PBT-01 は助言、PBT-02・03・07 は必須のため設計に織り込む）
- [x] Step 5: フロントエンドの部品、状態、検証、API との接点を決める
- [x] Step 6: 成果物を作る（`business-logic-model.md`、`business-rules.md`、`domain-entities.md`、`frontend-components.md`）
- [ ] Step 7: ユーザーの承認を得る

## 確認質問について

要件定義の段階で、仕様に影響する選択（ワイルドカード、複数語、長さ上限、実装方式、既存経路の扱い）は確認済み。この段階では、確認の必要な曖昧さは残っていないと判断し、質問をしなかった。代わりに、質問せずに決めた設計判断を `business-rules.md` の末尾に一覧にした。変更したい点は承認時に伝えられる。
