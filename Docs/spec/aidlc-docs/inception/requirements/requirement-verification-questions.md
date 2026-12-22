# 要件確認の質問

課題シート（`recurring-reservation.md`、RSV-01〜05 と受入条件）は明確ですが、シートに書かれていない点があります。各質問の `[Answer]:` の後ろに、選択肢の文字を記入してください。最後の 3 問は、AI-DLC の拡張ルールを適用するかどうかの確認です。

実装方式の設計判断（`reservation_series` テーブルを別に作るか、`series_id` を持たせるか、`checkConflict` を全件チェック後に INSERT するか 1 件ずつ行うか）は、設計のステージで扱うため、ここでは聞きません。

## Question 1

要件定義書（`docs-next/docs/spec/requirements.md`）への反映は、どうしますか。

課題シートの要件 ID（RSV-01〜05）は、要件定義書の既存の RSV-01〜07（予約一覧・編集・キャンセルの要件）と番号が重なります。課題シートの「更新が必要な spec」には、`er-diagram.md`、`api-spec.md`、`screen-spec.md` の 3 つが挙げられ、`requirements.md` は含まれていません。

A) 更新しない（課題シートの影響範囲どおり。AI-DLC の成果物では、番号の重複を避けて FR-01 のような別の ID を使い、課題シートの RSV との対応を併記する）

B) UC-03 の節に、機能要件として追記する（番号は既存の RSV-07 の次から振り直し、課題シートの RSV との対応を併記する）

C) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 2

繰り返しの終了日（`recurrenceUntil`）の扱いは、どうしますか。「開始日から終了日まで」の範囲の端をどう扱うかを決めます。

A) 終了日の当日を含める（開始日時の日付が、終了日以前である発生分を、すべて作る）

B) 終了日の当日を含めない（開始日時の日付が、終了日より前である発生分だけを作る）

C) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 3

「毎月」で、開始日の日付が、その月に存在しない場合（たとえば 31 日を開始日にして、30 日までの月や 2 月が来たとき）は、どうしますか。

A) その月は、予約を作らずにスキップする

B) その月の末日に寄せて、予約を作る

C) 申請を受け付けず、エラーにする（422）

D) Other (please describe after [Answer]: tag below)

[Answer]: B

## Question 4

一括で作れる予約の件数に、上限を設けますか。

A) 設けない

B) 設ける（上限を超えたら 422 `VALIDATION_ERROR` を返す）。上限の件数は、Other で指定してください

C) Other (please describe after [Answer]: tag below)

[Answer]: B　20件まで一括可能

## Question 5

承認が必要なリソース（`requires_approval = true`）で繰り返し予約を申請したとき、承認ステップはどうしますか。

既存の仕組みでは、予約 1 件につき、承認ステップが 1 件作られ、承認は 1 件ずつ行います。課題シートの RSV-03 は、一括作成した予約を、それぞれ独立した予約として管理すると定めています。

A) 既存のとおり、予約 1 件ごとに承認ステップを作る（承認者は、1 件ずつ承認・却下する）

B) 繰り返し全体を、1 回の承認・却下で扱えるようにする（既存の承認フローの変更を伴う）

C) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 6

`POST /api/reservations` のレスポンスの形は、どうしますか。課題シートは「複数件返却」を追記すると定めていますが、形は指定していません。

現状は、単一のオブジェクトを `201 Created` で返し、frontend のスキーマも単一を前提にしています。「繰り返さない」を選んだ場合は、従来どおり 1 件の予約として登録されることが、受入条件に含まれます。

A) 常に配列で返す（「繰り返さない」でも、1 件の配列。既存のクライアントと frontend のスキーマを、あわせて変更する）

B) 「繰り返さない」のときは、従来どおり単一のオブジェクト、繰り返しのときだけ配列で返す（応答の形が、リクエストによって変わる）

C) 常にオブジェクトで返し、その中に、作成した予約の配列を持たせる（既存のクライアントの変更が必要）

D) Other (please describe after [Answer]: tag below)

[Answer]: B

## Question 7

今回のスコープに、繰り返しの予約をまとめて扱う操作（一括変更、一括キャンセル、シリーズ単位の表示）を含めますか。

A) 含めない（課題シートの RSV-03 どおり、作成した予約は、個別にキャンセル・変更する。一括で扱う操作は、将来の課題とする）

B) 一括キャンセルだけ含める

C) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 8

セキュリティ拡張（Security Baseline）のルールを、このプロジェクトで適用しますか。

A) 適用する（SECURITY のルールをすべて、ブロックする制約として強制する。本番水準のアプリ向け）

B) 適用しない（PoC、プロトタイプ、実験的なプロジェクト向け）

C) Other (please describe after [Answer]: tag below)

[Answer]: B

## Question 9

レジリエンス拡張（Resiliency Baseline）を、このプロジェクトで適用しますか。AWS Well-Architected の信頼性の柱に基づく、設計時の指針です。本番対応を保証するものではありません。

A) 適用する（業務上重要なシステム向けの、設計時のベストプラクティスとして）

B) 適用しない（PoC、プロトタイプ、実験的なプロジェクト向け）

C) Other (please describe after [Answer]: tag below)

[Answer]: B

## Question 10

プロパティベーステスト（PBT）拡張のルールを、このプロジェクトで適用しますか。今回は、繰り返しの日付を生成するロジック（毎週、毎月、月末の扱い）が、対象になりえます。

A) 適用する（すべての PBT ルールを、ブロックする制約として強制する。業務ロジックやデータ変換、状態を持つ部品がある場合向け）

B) 一部だけ適用する（純粋関数とシリアライズの往復だけに適用する。日付の生成ロジックを、純粋関数として切り出して適用する想定）

C) 適用しない（単純な CRUD、UI だけ、薄い連携層など向け）

D) Other (please describe after [Answer]: tag below)

[Answer]: C
