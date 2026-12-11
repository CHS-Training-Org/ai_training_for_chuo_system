# Requirement Verification Questions

対象: `docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`（リソース一覧の検索・フィルタ追加）

BookFlow では質問を `AskUserQuestion` で行ったため、回答は学習者がチャットで選んだ内容を転記したものである（`.claude/rules/aidlc-questions.md`）。

## Question 1: 拡張ルール

Security Baseline / Resiliency Baseline / Property-Based Testing のうち、有効にするものはあるか。

A) Security Baseline

B) Resiliency Baseline

C) Property-Based Testing

X) Other

[Answer]: 初回は何も選択されず空だった。確認の再質問で「すべて無効で進める」と回答

## Question 2: 空白を含むキーワードの扱い

A) 全体を 1 つの文字列として部分一致（前後の空白は除去、空白のみは条件なし）

B) 空白で分割し、各語の AND 一致

X) Other

[Answer]: A

## Question 3: `%` と `_` の扱い

A) 通常の文字として検索（LIKE のワイルドカードをエスケープ）

B) エスケープしない

X) Other

[Answer]: A

## Question 4: 検索ロジックの実装方式

A) JPA Specification

B) `@Query` のカスタム JPQL

C) 派生クエリの追加

X) Other

[Answer]: 学習者の依頼で、規約と ADR-012 を確認して提案した。ADR-012 は「JPQL の Specification / `@Query` での対応を優先」と明記しており適合する。提案（A: JPA Specification）に対し、確認の再質問で「JPA Specification で進める」と回答
