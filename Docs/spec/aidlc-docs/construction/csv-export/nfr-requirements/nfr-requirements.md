# NFR Requirements（csv-export）

出典: `requirements.md` NFR-01〜05、Functional Design、本ステージの回答（Q1〜Q4 = A）

## 1. 性能・スケーラビリティ
- **NFR-P1**: 出力件数によらず、アプリのメモリ使用量は 1 ページ分（500 件）で頭打ちになる。全件をメモリに載せない。
- **NFR-P2**: 数値の合否基準は設けない（Q3=A）。管理者向けの低頻度機能であり、シートに数値目標がないため。
- **NFR-P3**: 10 万件規模の手動確認は、Build and Test の手順書に**任意**の項目として載せる（開発 DB に件数を投入し、ダウンロード完了とメモリの安定を確認する）。CI の性能テストは追加しない。
- **NFR-P4**: N+1 を出さない。1 ページにつき SELECT 1 本（`JOIN FETCH`）。`count` クエリは発行しない。

## 2. 信頼性
- **NFR-R1**: 書き出し中の例外はログ（ERROR）に記録し、接続を異常終了させる。クライアントの切断は DEBUG ログのみ。
- **NFR-R2**: 検証エラー（400）はレスポンス開始前に確定する。
- **NFR-R3**: ページ間のトランザクションは分かれるため、出力中の更新で行の重複・欠落が起こりうる。許容する（スナップショット整合性は求めない）。

## 3. セキュリティ（Security Baseline 拡張は無効。本機能固有の対策のみ）
- **NFR-S1**: 認可は BE の `@PreAuthorize("hasRole('ADMIN')")`。FE のガードは見た目のみ。
- **NFR-S2**: CSV インジェクション対策（先頭 `= + - @` に `'` を前置）。
- **NFR-S3**: `Cache-Control: no-store`（BE と Route Handler の両方）。個人情報を含む帳票のため。
- **NFR-S4**: Route Handler は `from`・`to`・`status` のみ転送する（ホワイトリスト）。JWT はサーバー側でだけ扱い、ブラウザに出さない。
- **NFR-S5**: ASYNC ディスパッチと Spring Security の相互作用を、Code Generation で `MockMvc` と実機により検証する（`business-logic-model.md` §7）。
- **NFR-S6（監査記録、Q4=A）**: ダウンロードごとに INFO の構造化ログを 1 件出す。項目: 実行ユーザー ID、`from`、`to`、`status`、出力件数、所要時間（ミリ秒）。申請者名・リソース名・目的などの中身は記録しない。完了時（正常終了）に出す。異常終了は NFR-R1 の ERROR で別に残す。

## 4. 保守性・テスト容易性
- **NFR-M1**: CSV 整形（`ReservationCsvFormatter`）は純粋なクラスで、HTTP・DB に依存しない。
- **NFR-M2**: 4 レイヤーの依存方向を守る（presentation → application → domain）。Checkstyle・Spotless に通す。
- **NFR-M3**: 例外・エラーコードは既存の `ErrorCode`・`ValidationException`・`GlobalExceptionHandler` を再利用し、新しいエラーコードを増やさない。
- **NFR-M4**: FE のラベルは `labels.ts` を再利用する。BE の日本語ステータスラベルは `ReservationCsvFormatter` に置き、`labels.ts` と一致することをテストで確認する。

## 5. PBT の運用（PBT-08）
- **NFR-T1**: プロパティテストは通常のテスト（`./gradlew test`）に含め、CI で実行される。除外しない。
- **NFR-T2**: 失敗時は、jqwik が出力するシードと縮小後の最小の入力をログに残す（jqwik の既定の挙動を無効にしない）。
- **NFR-T3**: 試行回数は既定の 1000 回（Q2=A）。縮小は有効のまま。
- **NFR-T4**: `.jqwik-database`（失敗した入力の再生用）は `.gitignore` に追加する（Q2=A）。
- **NFR-T5**: PBT で見つかった失敗は、例示ベースの回帰テストとして恒久的に追加する（PBT-10 は助言）。
