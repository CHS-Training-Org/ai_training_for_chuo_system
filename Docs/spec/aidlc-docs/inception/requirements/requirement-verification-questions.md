# Requirement Verification Questions

要求シート（`docs-next/docs/spec/enhancements/beginner/resource-list-filter.md`）が決めていない点への確認事項。学習者の指示「要件を満たしていれば良いので、要件を満たすものを採用してください」に基づき、要件と受入条件を満たす最小の選択肢を採用した。

## Question 1
キーワードに `%` や `_` が含まれる場合の扱い。

A) 文字として検索する（エスケープする）

B) ワイルドカードのまま渡す

X) Other

[Answer]: A（受入条件「キーワードを含む結果のみが表示される」を満たすため）

## Question 2
キーワードの空白の扱い。

A) 前後の空白を除去し、全体を 1 つの部分一致にする。空白だけは未指定と同じ

B) 空白で区切った複数語の AND 検索

X) Other

[Answer]: A（受入条件「空にして絞り込むと条件が解除される」と RES-01 の「部分一致」に沿うため）

## Question 3
キーワードの長さの上限。

A) 設けない

B) 設ける（100 文字、超過は 400）

X) Other

[Answer]: A（要件にないため）

## Question 4
検索ロジックの実装方式。

A) JPA の Specification

B) `@Query` のカスタム JPQL

X) Other

[Answer]: A（要件はどちらでも満たせる。Repository のメソッド増加を避けられるため。Workflow Planning で再確認できる）

## Question: Security Extensions
セキュリティ拡張のルールを適用するか。

A) 適用する

B) 適用しない

[Answer]: B（要件にないため。キーワードは SQL にパラメータとして渡し、文字列連結はしない）

## Question: Resiliency Extensions
レジリエンス拡張のルールを適用するか。

A) 適用する

B) 適用しない

[Answer]: B（要件にないため）

## Question: Property-Based Testing Extension
プロパティベーステスト拡張のルールを適用するか。

A) 適用する

B) 一部適用する

C) 適用しない

[Answer]: C（要件にないため）
