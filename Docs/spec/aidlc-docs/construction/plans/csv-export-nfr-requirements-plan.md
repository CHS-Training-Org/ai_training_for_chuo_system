# NFR Requirements Plan（ユニット: csv-export）

入力: Functional Design（`business-logic-model.md` ほか）、`requirements.md` の NFR-01〜NFR-05

## 計画（チェックボックス）

- [x] Step 1: 機能設計の分析
- [x] Step 2: 本計画の作成
- [x] Step 3: 確認質問の作成（下記）
- [x] Step 5: 回答の分析と、曖昧さの解消
- [x] Step 6-1: `nfr-requirements.md`（性能・信頼性・セキュリティ・保守性・テスト容易性）
- [x] Step 6-2: `tech-stack-decisions.md`（jqwik の選定と `build.gradle.kts` への追加、PBT-09。ストリーミング方式、CSV の手書き）
- [ ] Step 7-9: 完了メッセージ、承認、状態更新

## 調べて分かったこと（質問の背景）

- jqwik の最新は **1.10.2**（Maven Central、2026-10-10 更新）。これが依存する JUnit Platform は **1.14.4**（JUnit 5.14 系）。
- このプロジェクトは Spring Boot 4.0 で、解決される JUnit は **6.0.3**（Platform 6.x）。jqwik 1.10.2 が JUnit Platform 6 で動くかは、ここでは**未確認**（実際にテストを走らせないと分からない）。Code Generation の最初に、最小のプロパティテストを 1 本走らせて確かめる。
- Security / Resiliency 拡張は無効。PBT は Partial（PBT-02・03・07・08・09）。

## 確認質問

各質問の `[Answer]:` の後ろに記号を書いてください。「おすすめ」は私の提案です。

## Question 1
PBT フレームワークは jqwik 1.10.2 でよいですか？ 上記のとおり JUnit 6 との互換性が未確認なので、動かなかった場合の方針も決めておきたいです。

A) jqwik 1.10.2 を選ぶ。Code Generation の最初に動作を確認する。動かない場合は、その時点で止めて、代替案（別バージョン、または別の方式）を再度ご相談する（おすすめ。PBT-09 の要件（生成器・縮小・シード再現・JUnit 統合）を満たす唯一の現実的な Java の選択肢）

B) jqwik 1.10.2 を選ぶ。動かない場合は、フレームワークなしで、`java.util.Random` にシードを固定した手書きのランダムテストに切り替える（縮小機能がないため PBT-08 を満たせない。ルールの例外として記録する）

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 2
jqwik の設定（`backend/src/test/resources/jqwik.properties`）はどうしますか？ 失敗時はシードと縮小後の入力が必ず出力されます（PBT-08）。

A) 試行回数は既定の 1000 回。失敗の再現情報を保存する `.jqwik-database` ファイルは `.gitignore` に追加して残す（前回失敗した入力を次回の実行で優先して試す。おすすめ）

B) 試行回数は 200 回に減らして CI を速くする。`.jqwik-database` は使わない（`database` を無効化）

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 3
性能の目標はどうしますか？

A) 数値の合否は設けない。「出力件数によらず、メモリ使用量は 500 件分で頭打ち」という設計上の性質だけを要件とし、10 万件の手動での確認（開発 DB に件数を投入して、ダウンロード完了を確かめる）は、Build and Test の手順書に任意の項目として載せる（おすすめ。管理者向けの低頻度機能で、シートに数値目標がない）

B) 目標を決める（例: 10 万件を 30 秒以内）。自動の性能テストを CI に追加する

X) Other (please describe after [Answer]: tag below)

[Answer]: A

## Question 4
ダウンロードの記録（監査ログ）はどうしますか？ 帳票は全員の予約（申請者名・目的を含む）を持ち出せるため、誰がいつ出力したかを残すかどうかの判断です。

A) アプリケーションログ（INFO、構造化ログ）に、実行ユーザー ID、`from`・`to`・`status`、出力件数、所要時間を記録する。申請者名や目的などの中身は記録しない（おすすめ。実装が小さく、既存の `logstash-logback-encoder` にそのまま乗る）

B) 記録しない

X) Other (please describe after [Answer]: tag below)

[Answer]: A
