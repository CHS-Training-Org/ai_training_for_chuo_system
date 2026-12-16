# 要件確認の質問

課題シート（`resource-list-filter.md`、RES-01〜04 と受入条件）は明確ですが、シートに書かれていない点があります。各質問の `[Answer]:` の後ろに、選択肢の文字を記入してください。最後の 3 問は、AI-DLC の拡張ルールを適用するかどうかの確認です。

## Question 1

キーワードの前後の空白は、どう扱いますか。

A) 前後の空白を除去し、空になった場合は「キーワード未指定」として扱う

B) 入力された文字列をそのまま検索に使う（空白だけの入力も、その空白を含むリソースを探す）

C) Other (please describe after [Answer]: tag below)

[Answer]: B

## Question 2

検索語に含まれる `%` `_` `\` は、どう扱いますか。SQL の LIKE ではこれらが特別な意味を持ちます。

A) 文字そのものとして扱う（「%」と入力すれば、名称や説明に「%」を含むものだけがヒットする）

B) 特別な処理はしない（「%」は任意の文字列、「_」は任意の 1 文字として働く）

C) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 3

キーワードの長さに上限を設けますか。

A) 設けない

B) 設ける（上限を超えたら 400 `VALIDATION_ERROR` を返す）。上限の文字数は、Other で指定してください

C) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 4

キーワードまたは期間で絞り込んで結果が 0 件のとき、画面にどう表示しますか。

A) 既存の文言を変えない（期間指定のときは「指定した時間帯に空きのあるリソースがありません。」、それ以外は「リソースがありません。」）

B) キーワードや期間を指定して 0 件のときは、「条件に一致するリソースがありません。」に統一する

C) Other (please describe after [Answer]: tag below)

[Answer]: B

## Question 5

セキュリティ拡張（Security Baseline）のルールを、このプロジェクトで適用しますか。

A) 適用する（SECURITY のルールをすべて、ブロックする制約として強制する。本番水準のアプリ向け）

B) 適用しない（PoC、プロトタイプ、実験的なプロジェクト向け）

C) Other (please describe after [Answer]: tag below)

[Answer]: B

## Question 6

レジリエンス拡張（Resiliency Baseline）を、このプロジェクトで適用しますか。AWS Well-Architected の信頼性の柱に基づく、設計時の指針です。本番対応を保証するものではありません。

A) 適用する（業務上重要なシステム向けの、設計時のベストプラクティスとして）

B) 適用しない（PoC、プロトタイプ、実験的なプロジェクト向け）

C) Other (please describe after [Answer]: tag below)

[Answer]: B

## Question 7

プロパティベーステスト（PBT）拡張のルールを、このプロジェクトで適用しますか。

A) 適用する（すべての PBT ルールを、ブロックする制約として強制する。業務ロジックやデータ変換、状態を持つ部品がある場合向け）

B) 一部だけ適用する（純粋関数とシリアライズの往復だけに適用する）

C) 適用しない（単純な CRUD、UI だけ、薄い連携層など向け）

D) Other (please describe after [Answer]: tag below)

[Answer]: C
